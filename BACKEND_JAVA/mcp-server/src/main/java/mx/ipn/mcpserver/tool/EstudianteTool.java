package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.*;
import mx.ipn.mcpserver.exception.BusinessException;
import mx.ipn.mcpserver.service.EstudianteService;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class EstudianteTool implements ProveedorDeTools {

    private final EstudianteService estudianteService;
    private final FabricaDeTools fabrica;

    @Override
    public List<SyncToolSpecification> tools() {
        return List.of(
                fabrica.consulta("consultar_estudiante",
                        "Consulta la información general de un estudiante usando su boleta.",
                        args -> estudianteService.findByBoleta(texto(args, "boleta"))),

                fabrica.escritura("registrar_estudiante",
                        "Registra un estudiante nuevo. Requiere boleta, nombre, correo, telefono y programaAcademico como texto. programaAcademico debe ser la clave o el nombre exacto de un programa existente. No crea duplicados de boleta ni teléfono; devuelve el resultado y los datos del estudiante creado.",
                        false, this::registrar),

                fabrica.escritura("actualizar_estudiante",
                        "Actualiza parcialmente un estudiante existente identificado por boleta, sin cambiar su boleta. Proporciona al menos uno de nombre, correo, telefono o programaAcademico. Los campos omitidos o null conservan su valor; los textos vacíos se rechazan. Devuelve el resultado y el estudiante completo actualizado.",
                        true, this::actualizar),

                fabrica.escritura("eliminar_estudiante",
                        "Elimina de MySQL al estudiante identificado por boleta únicamente si no tiene información relacionada que impida eliminarlo. Las inscripciones activas o inactivas bloquean la eliminación. No elimina registros relacionados ni documentos de MongoDB. Devuelve el resultado y, si se eliminó, los datos del estudiante afectado.",
                        true, this::eliminar));
    }

    private RespuestaEstudianteDTO registrar(Map<String, Object> args) {
        RegistrarEstudianteDTO dto = fabrica.convertir(args, RegistrarEstudianteDTO.class);
        try {
            EstudianteDTO estudiante = estudianteService.registrarEstudiante(dto);
            return new RespuestaEstudianteDTO(true, null, "Estudiante registrado correctamente.", estudiante);
        } catch (BusinessException ex) {
            //registrar_estudiante no incluye codigo en su contrato
            return new RespuestaEstudianteDTO(false, null, ex.getMessage(), null);
        }
    }

    private RespuestaEstudianteDTO actualizar(Map<String, Object> args) {
        String boleta = texto(args, "boleta");
        ActualizarEstudianteDTO dto = fabrica.convertir(args, ActualizarEstudianteDTO.class);
        try {
            EstudianteDTO estudiante = estudianteService.actualizarEstudiante(boleta, dto);
            return new RespuestaEstudianteDTO(true, "ACTUALIZADO",
                    "Estudiante actualizado correctamente.", estudiante);
        } catch (BusinessException ex) {
            return fallo(ex);
        }
    }

    private RespuestaEstudianteDTO eliminar(Map<String, Object> args) {
        try {
            EstudianteDTO estudiante = estudianteService.eliminarEstudiante(texto(args, "boleta"));
            return new RespuestaEstudianteDTO(true, "ELIMINADO",
                    "Estudiante eliminado correctamente de MySQL.", estudiante);
        } catch (BusinessException ex) {
            return fallo(ex);
        } catch (DataAccessException | TransactionException ex) {
            //Fallo al confirmar la transaccion: no se puede asegurar el resultado
            return new RespuestaEstudianteDTO(false, "ERROR_ELIMINACION",
                    "No fue posible confirmar la eliminación. Consulta el estado del estudiante antes de reintentar.",
                    null);
        }
    }

    private RespuestaEstudianteDTO fallo(BusinessException ex) {
        return new RespuestaEstudianteDTO(false, ex.getCodigo(), ex.getMessage(), null);
    }

    private String texto(Map<String, Object> args, String nombre) {
        return (String) args.get(nombre);
    }
}
