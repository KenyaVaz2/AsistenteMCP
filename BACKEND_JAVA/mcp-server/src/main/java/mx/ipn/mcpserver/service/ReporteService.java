package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.GrupoDAO;
import mx.ipn.mcpserver.dao.InscripcionDAO;
import mx.ipn.mcpserver.dao.MateriaDAO;
import mx.ipn.mcpserver.dao.ProfesorDAO;
import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.ArchivoDTO;
import mx.ipn.mcpserver.dto.CargaAcademicaDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.dto.ExpedienteDTO;
import mx.ipn.mcpserver.dto.HistorialDTO;
import mx.ipn.mcpserver.dto.MateriaHistorialDTO;
import mx.ipn.mcpserver.dto.MateriaReporteDTO;
import mx.ipn.mcpserver.dto.PeriodoHistorialDTO;
import mx.ipn.mcpserver.dto.ReporteExpedienteDTO;
import mx.ipn.mcpserver.entity.EstadoInscripcion;
import mx.ipn.mcpserver.entity.Grupo;
import mx.ipn.mcpserver.entity.Materia;
import mx.ipn.mcpserver.entity.Profesor;
import mx.ipn.mcpserver.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Expediente academico en PDF. Reutiliza los Services de consulta; solo genera o guarda cuando
 * se le pide. {@link #generarExpediente} sirve tambien para adjuntar el PDF a un correo.
 */
@Service
@RequiredArgsConstructor
public class ReporteService {

    private static final String TIPO_PDF = "application/pdf";
    private static final String APROBADA = "APROBADA";

    private final ExpedienteService expedienteService;
    private final CargaAcademicaService cargaAcademicaService;
    private final ArchivoService archivoService;
    private final ExpedientePdfService pdfService;
    private final InscripcionDAO inscripcionDAO;
    private final MateriaDAO materiaDAO;
    private final GrupoDAO grupoDAO;
    private final ProfesorDAO profesorDAO;

    /** Genera el PDF en memoria. No guarda nada. */
    public ArchivoContenidoDTO generarExpediente(String boleta) {
        ReporteExpedienteDTO datos = reunirDatos(boleta);
        return new ArchivoContenidoDTO(
                "expediente_" + datos.getEstudiante().getBoleta() + ".pdf",
                TIPO_PDF,
                pdfService.generar(datos));
    }

    /** Genera el PDF y lo guarda como un archivo nuevo del estudiante. */
    public ArchivoDTO guardarExpediente(String boleta) {
        ArchivoContenidoDTO pdf = generarExpediente(boleta);
        return archivoService.guardar(boleta, pdf.getNombre(), pdf.getTipoMime(), pdf.getContenido());
    }

    private ReporteExpedienteDTO reunirDatos(String boleta) {
        if (boleta == null || boleta.isBlank()) {
            throw new BadRequestException("El dato boleta es obligatorio.");
        }
        ExpedienteDTO expediente = expedienteService.findByBoleta(boleta.strip());
        EstudianteDTO estudiante = expediente.getEstudiante();

        List<MateriaReporteDTO> historial = resolverHistorial(expediente.getHistorial());
        Collection<MateriaReporteDTO> ultimos = ultimoIntentoPorMateria(historial);
        List<MateriaReporteDTO> aprobadas = ultimos.stream()
                .filter(materia -> APROBADA.equals(materia.getEstado()))
                .toList();

        return new ReporteExpedienteDTO(
                estudiante,
                historial,
                promedio(ultimos),
                aprobadas.size(),
                aprobadas.stream().map(MateriaReporteDTO::getCreditos).filter(Objects::nonNull)
                        .mapToInt(Integer::intValue).sum(),
                materiasEnCurso(estudiante));
    }

    //Los periodos salen de las inscripciones activas: no hay ninguno escrito en el codigo
    private List<CargaAcademicaDTO> materiasEnCurso(EstudianteDTO estudiante) {
        return inscripcionDAO
                .findPeriodosByEstudianteIdAndEstado(estudiante.getId(), EstadoInscripcion.ACTIVA)
                .stream()
                .map(periodo -> cargaAcademicaService.findByBoletaAndPeriodo(estudiante.getBoleta(), periodo))
                .toList();
    }

    //El historial (MongoDB) solo guarda IDs: los nombres se leen de MySQL en una consulta por catalogo
    private List<MateriaReporteDTO> resolverHistorial(HistorialDTO historial) {
        if (historial == null || historial.getPeriodos() == null) {
            return List.of();
        }
        List<MateriaHistorialDTO> cursadas = historial.getPeriodos().stream()
                .flatMap(periodo -> periodo.getMaterias().stream())
                .toList();

        Map<Integer, Materia> materias = porId(materiaDAO.findAllById(
                ids(cursadas, MateriaHistorialDTO::getMateriaId)), Materia::getId);
        Map<Integer, Grupo> grupos = porId(grupoDAO.findAllById(
                ids(cursadas, MateriaHistorialDTO::getGrupoId)), Grupo::getId);
        Map<Integer, Profesor> profesores = porId(profesorDAO.findAllById(
                ids(cursadas, MateriaHistorialDTO::getProfesorId)), Profesor::getId);

        List<MateriaReporteDTO> resultado = new ArrayList<>();
        historial.getPeriodos().stream()
                .sorted(Comparator.comparing(PeriodoHistorialDTO::getPeriodo))
                .forEach(periodo -> periodo.getMaterias().forEach(cursada -> {
                    Materia materia = materias.get(cursada.getMateriaId());
                    Grupo grupo = grupos.get(cursada.getGrupoId());
                    Profesor profesor = profesores.get(cursada.getProfesorId());
                    resultado.add(new MateriaReporteDTO(
                            periodo.getPeriodo(),
                            periodo.getSemestre(),
                            cursada.getMateriaId(),
                            materia == null ? null : materia.getClave(),
                            materia == null ? "Materia no encontrada (ID " + cursada.getMateriaId() + ")"
                                    : materia.getNombre(),
                            materia == null ? null : materia.getCreditos(),
                            grupo == null ? null : grupo.getClaveGrupo(),
                            profesor == null ? null : profesor.getNombre(),
                            cursada.getCalificacion(),
                            cursada.getEstado(),
                            cursada.getTipoCurso(),
                            cursada.getIntento()));
                }));
        return resultado;
    }

    //De cada materia cuenta el periodo mas reciente y, dentro de el, el intento mayor
    private Collection<MateriaReporteDTO> ultimoIntentoPorMateria(List<MateriaReporteDTO> historial) {
        Comparator<MateriaReporteDTO> antiguedad = Comparator
                .comparing(MateriaReporteDTO::getPeriodo)
                .thenComparing(MateriaReporteDTO::getIntento, Comparator.nullsFirst(Comparator.naturalOrder()));
        return historial.stream()
                .collect(Collectors.toMap(MateriaReporteDTO::getMateriaId, Function.identity(),
                        BinaryOperator.maxBy(antiguedad), LinkedHashMap::new))
                .values();
    }

    //Promedio simple (sin ponderar por creditos), incluidas las reprobadas; dos decimales
    private BigDecimal promedio(Collection<MateriaReporteDTO> materias) {
        List<BigDecimal> calificaciones = materias.stream()
                .map(MateriaReporteDTO::getCalificacion)
                .filter(Objects::nonNull)
                .map(BigDecimal::valueOf)
                .toList();
        if (calificaciones.isEmpty()) {
            return null;
        }
        return calificaciones.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(calificaciones.size()), 2, RoundingMode.HALF_UP);
    }

    private Set<Integer> ids(List<MateriaHistorialDTO> cursadas, Function<MateriaHistorialDTO, Integer> id) {
        return cursadas.stream().map(id).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    private <T> Map<Integer, T> porId(List<T> elementos, Function<T, Integer> id) {
        return elementos.stream().collect(Collectors.toMap(id, Function.identity()));
    }
}
