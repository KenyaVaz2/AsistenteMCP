package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.service.GrupoService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class GrupoTool implements ProveedorDeTools {

    private final GrupoService grupoService;
    private final FabricaDeTools fabrica;

    @Override
    public List<SyncToolSpecification> tools() {
        return List.of(fabrica.consulta("consultar_grupo",
                "Consulta un grupo académico mediante los argumentos claveGrupo y periodo de tipo texto. Devuelve sus datos básicos, materias, profesor asignado y cupo de cada grupo-materia.",
                args -> grupoService.findByClaveGrupoAndPeriodo(
                        (String) args.get("claveGrupo"), (String) args.get("periodo"))));
    }
}
