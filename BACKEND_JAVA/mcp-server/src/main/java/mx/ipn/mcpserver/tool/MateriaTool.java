package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.service.MateriaService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class MateriaTool implements ProveedorDeTools {

    private final MateriaService materiaService;
    private final FabricaDeTools fabrica;

    @Override
    public List<SyncToolSpecification> tools() {
        return List.of(fabrica.consulta("consultar_materia",
                "Consulta la información general de una materia usando el argumento clave de tipo texto, por ejemplo ISC202.",
                args -> materiaService.findByClave((String) args.get("clave"))));
    }
}
