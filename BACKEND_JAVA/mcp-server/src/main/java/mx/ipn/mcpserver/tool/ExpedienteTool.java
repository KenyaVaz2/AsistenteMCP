package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.service.ExpedienteService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ExpedienteTool implements ProveedorDeTools {

    private final ExpedienteService expedienteService;
    private final FabricaDeTools fabrica;

    @Override
    public List<SyncToolSpecification> tools() {
        return List.of(fabrica.consulta("consultar_expediente",
                "Consulta el expediente completo de un estudiante usando su boleta, combinando información de MySQL y MongoDB.",
                args -> expedienteService.findByBoleta((String) args.get("boleta"))));
    }
}
