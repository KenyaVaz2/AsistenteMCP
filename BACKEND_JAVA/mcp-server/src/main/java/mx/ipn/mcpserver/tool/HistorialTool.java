package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.service.HistorialService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class HistorialTool implements ProveedorDeTools {

    private final HistorialService historialService;
    private final FabricaDeTools fabrica;

    @Override
    public List<SyncToolSpecification> tools() {
        return List.of(fabrica.consulta("consultar_historial",
                "Consulta el historial académico de un estudiante usando su ID.",
                args -> historialService.findByEstudianteId(
                        fabrica.convertir(args.get("estudianteId"), Integer.class))));
    }
}
