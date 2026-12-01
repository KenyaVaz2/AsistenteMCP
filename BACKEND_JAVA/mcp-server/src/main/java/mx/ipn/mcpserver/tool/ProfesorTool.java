package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.service.ProfesorService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ProfesorTool implements ProveedorDeTools {

    private final ProfesorService profesorService;
    private final FabricaDeTools fabrica;

    @Override
    public List<SyncToolSpecification> tools() {
        return List.of(fabrica.consulta("consultar_profesor",
                "Consulta la información general de un profesor usando el argumento numeroEmpleado de tipo texto, por ejemplo EMP001.",
                args -> profesorService.findByNumeroEmpleado((String) args.get("numeroEmpleado"))));
    }
}
