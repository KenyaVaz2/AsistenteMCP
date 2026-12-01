package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mx.ipn.mcpserver.dao.EvaluacionMateriaDAO;
import mx.ipn.mcpserver.document.Evaluacion;
import mx.ipn.mcpserver.document.EvaluacionMateria;
import mx.ipn.mcpserver.dto.*;
import mx.ipn.mcpserver.exception.BadRequestException;
import mx.ipn.mcpserver.exception.DuplicateResourceException;
import mx.ipn.mcpserver.exception.PersistenciaException;
import org.bson.BsonInvalidOperationException;
import org.bson.BsonSerializationException;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mapping.MappingException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EvaluacionService {

    private static final Sort ORDEN = Sort.by("materiaId", "grupoMateriaId", "intento", "id");
    private static final List<String> ORDEN_CAMPOS = List.of("estudianteId", "grupoMateriaId", "materiaId",
            "grupoId", "profesorId", "intento", "periodo", "calificacionFinal", "evaluaciones");
    private static final Set<String> CAMPOS_ENTREGABLE = Set.of("nombre", "tipo", "referencia");

    private final EvaluacionMateriaDAO evaluacionDAO;
    private final ValidadorDTO validador;

    public List<EvaluacionesDTO> findByEstudianteIdAndPeriodo(Integer estudianteId, String periodo) {
        return evaluacionDAO.findByEstudianteIdAndPeriodo(estudianteId, periodo, ORDEN)
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    /**
     * Inserta un documento nuevo en MongoDB. No modifica evaluaciones
     * existentes, no consulta MySQL y no calcula la calificacion final.
     */
    public EvaluacionesDTO registrarEvaluacion(RegistrarEvaluacionDTO dto) {
        validador.validar(dto, ORDEN_CAMPOS);

        try {
            EvaluacionMateria documento = convertirADocumento(dto);
            EvaluacionesDTO respuesta = convertirADTO(documento);
            //insert (no save): nunca sobrescribe un documento existente
            evaluacionDAO.insert(documento);
            return respuesta;
        } catch (DuplicateKeyException ex) {
            throw new DuplicateResourceException("DUPLICADO",
                    "Ya existe una evaluación del estudiante para esa materia, periodo e intento.");
        } catch (DataIntegrityViolationException ex) {
            log.warn("MongoDB rechazó el documento de evaluaciones: {}", ex.getMostSpecificCause().getMessage());
            throw new BadRequestException("El documento no cumple las restricciones de la colección evaluaciones.");
        } catch (DataAccessException ex) {
            log.error("Error al registrar evaluación del estudiante {}", dto.getEstudianteId(), ex);
            throw new PersistenciaException("ERROR",
                    "No se pudo confirmar el registro. Consulte las evaluaciones antes de reintentar.", ex);
        } catch (IllegalArgumentException | MappingException | BsonInvalidOperationException
                 | BsonSerializationException ex) {
            throw new BadRequestException(
                    "Los componentes contienen valores que no pueden representarse como un documento BSON válido.");
        }
    }

    // ----- DTO -> Document -----

    private EvaluacionMateria convertirADocumento(RegistrarEvaluacionDTO dto) {
        Instant ahora = Instant.now().truncatedTo(ChronoUnit.MILLIS);

        EvaluacionMateria documento = new EvaluacionMateria();
        documento.setEstudianteId(dto.getEstudianteId());
        documento.setGrupoMateriaId(dto.getGrupoMateriaId());
        documento.setMateriaId(dto.getMateriaId());
        documento.setGrupoId(dto.getGrupoId());
        documento.setProfesorId(dto.getProfesorId());
        documento.setPeriodo(dto.getPeriodo().strip());
        documento.setIntento(dto.getIntento());
        documento.setEvaluaciones(dto.getEvaluaciones().stream().map(this::convertirADocumento).toList());
        documento.setCalificacionFinal(dto.getCalificacionFinal());
        documento.setFechaCreacion(ahora);
        documento.setFechaActualizacion(ahora);
        return documento;
    }

    private Evaluacion convertirADocumento(ComponenteEvaluacionDTO dto) {
        Evaluacion evaluacion = new Evaluacion();
        evaluacion.setTipo(dto.getTipo().strip());
        evaluacion.setNombre(dto.getNombre().strip());
        evaluacion.setCalificacion(dto.getCalificacion());
        evaluacion.setPonderacion(dto.getPonderacion());
        evaluacion.setFecha(dto.getFecha().toInstant());
        evaluacion.setObservaciones(dto.getObservaciones() == null ? null : dto.getObservaciones().strip());
        evaluacion.setDetalles(dto.getDetalles() == null ? null : aDocumento(dto.getDetalles()));
        evaluacion.setEntregables(dto.getEntregables() == null
                ? null
                : dto.getEntregables().stream().map(this::convertirADocumento).toList());
        return evaluacion;
    }

    private Document convertirADocumento(EntregableDTO dto) {
        Document entregable = new Document("nombre", dto.getNombre().strip())
                .append("tipo", dto.getTipo().strip());
        if (dto.getReferencia() != null) {
            entregable.append("referencia", dto.getReferencia().strip());
        }
        if (dto.getCamposAdicionales() != null) {
            if (dto.getCamposAdicionales().keySet().stream().anyMatch(CAMPOS_ENTREGABLE::contains)) {
                throw new BadRequestException(
                        "Los campos adicionales no pueden reemplazar los campos del entregable.");
            }
            dto.getCamposAdicionales().forEach((clave, valor) -> entregable.append(clave, aBson(valor)));
        }
        return entregable;
    }

    private Document aDocumento(Map<?, ?> objeto) {
        Document documento = new Document();
        objeto.forEach((clave, valor) -> documento.append(String.valueOf(clave), aBson(valor)));
        return documento;
    }

    //Valores JSON -> BSON. Las claves nunca se interpretan como Extended JSON.
    private Object aBson(Object valor) {
        if (valor instanceof Map<?, ?> objeto) {
            return aDocumento(objeto);
        }
        if (valor instanceof List<?> lista) {
            return lista.stream().map(this::aBson).toList();
        }
        if (valor instanceof Double || valor instanceof Float) {
            return new Decimal128(BigDecimal.valueOf(((Number) valor).doubleValue()));
        }
        if (valor instanceof BigDecimal decimal) {
            return new Decimal128(decimal);
        }
        if (valor instanceof BigInteger entero) {
            return new Decimal128(new BigDecimal(entero));
        }
        return valor;
    }

    // ----- Document -> DTO -----

    private EvaluacionesDTO convertirADTO(EvaluacionMateria documento) {
        return new EvaluacionesDTO(
                documento.getEstudianteId(),
                documento.getGrupoMateriaId(),
                documento.getMateriaId(),
                documento.getGrupoId(),
                documento.getProfesorId(),
                documento.getPeriodo(),
                documento.getIntento(),
                documento.getEvaluaciones().stream().map(this::convertirADTO).toList(),
                documento.getCalificacionFinal(),
                documento.getFechaCreacion(),
                documento.getFechaActualizacion(),
                aJsonObjeto(documento.getCamposAdicionales()));
    }

    private EvaluacionDTO convertirADTO(Evaluacion evaluacion) {
        return new EvaluacionDTO(
                evaluacion.getTipo(),
                evaluacion.getNombre(),
                evaluacion.getCalificacion(),
                evaluacion.getPonderacion(),
                evaluacion.getFecha(),
                aJson(evaluacion.getDetalles()),
                aJson(evaluacion.getEntregables()),
                evaluacion.getObservaciones(),
                aJsonObjeto(evaluacion.getCamposAdicionales()));
    }

    private Map<String, Object> aJsonObjeto(Map<?, ?> objeto) {
        Map<String, Object> resultado = new LinkedHashMap<>();
        objeto.forEach((clave, valor) -> resultado.put(String.valueOf(clave), aJson(valor)));
        return resultado;
    }

    //Valores BSON -> JSON
    private Object aJson(Object valor) {
        if (valor instanceof Map<?, ?> objeto) {
            return aJsonObjeto(objeto);
        }
        if (valor instanceof List<?> lista) {
            return lista.stream().map(this::aJson).toList();
        }
        if (valor instanceof Decimal128 decimal) {
            return decimal.bigDecimalValue();
        }
        if (valor instanceof Date fecha) {
            return Map.of("$date", fecha.toInstant().toString());
        }
        if (valor instanceof ObjectId id) {
            return Map.of("$oid", id.toHexString());
        }
        return valor;
    }
}
