package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.EvaluacionesDTO;
import mx.ipn.mcpserver.dto.RegistrarEvaluacionDTO;
import mx.ipn.mcpserver.dto.RespuestaEvaluacionDTO;
import mx.ipn.mcpserver.exception.BusinessException;
import mx.ipn.mcpserver.service.EvaluacionService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class EvaluacionTool implements ProveedorDeTools {

    private final EvaluacionService evaluacionService;
    private final FabricaDeTools fabrica;

    @Override
    public List<SyncToolSpecification> tools() {
        return List.of(
                fabrica.consulta("consultar_evaluaciones",
                        "Consulta las evaluaciones detalladas de las materias de un estudiante para un periodo académico. Recibe estudianteId de tipo entero y periodo de tipo texto; devuelve una lista con las evaluaciones, detalles, entregables y calificación final almacenada de cada materia e intento.",
                        args -> evaluacionService.findByEstudianteIdAndPeriodo(
                                fabrica.convertir(args.get("estudianteId"), Integer.class),
                                (String) args.get("periodo"))),

                fabrica.escritura("registrar_evaluacion",
                        "Crea un documento de evaluaciones de una materia en MongoDB. Requiere los IDs lógicos conocidos de MySQL, periodo, intento y componentes evaluados. No modifica evaluaciones existentes ni consulta MySQL. No inventar IDs ni calificaciones; calificacionFinal es opcional y no se calcula.",
                        false, this::registrar));
    }

    private RespuestaEvaluacionDTO registrar(Map<String, Object> args) {
        RegistrarEvaluacionDTO dto = fabrica.convertir(args, RegistrarEvaluacionDTO.class);
        try {
            EvaluacionesDTO evaluacion = evaluacionService.registrarEvaluacion(dto);
            return new RespuestaEvaluacionDTO(true, "REGISTRADA", "Evaluación registrada correctamente.", evaluacion);
        } catch (BusinessException ex) {
            return new RespuestaEvaluacionDTO(false, ex.getCodigo(), ex.getMessage(), null);
        }
    }
}
