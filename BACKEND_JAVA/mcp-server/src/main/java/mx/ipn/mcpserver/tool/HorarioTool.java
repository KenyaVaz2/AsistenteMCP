package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.service.HorarioService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class HorarioTool implements ProveedorDeTools {

    private final HorarioService horarioService;
    private final FabricaDeTools fabrica;

    @Override
    public List<SyncToolSpecification> tools() {
        return List.of(fabrica.consulta("consultar_horario_estudiante",
                "Consulta el horario académico de un estudiante usando los argumentos boleta y periodo de tipo texto. Devuelve los bloques de horario de sus inscripciones activas, incluyendo materia, grupo, profesor, día, horas y salón.",
                args -> horarioService.findByBoletaAndPeriodo(
                        (String) args.get("boleta"), (String) args.get("periodo"))));
    }
}
