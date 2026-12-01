package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.service.CargaAcademicaService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CargaAcademicaTool implements ProveedorDeTools {

    private final CargaAcademicaService cargaAcademicaService;
    private final FabricaDeTools fabrica;

    @Override
    public List<SyncToolSpecification> tools() {
        return List.of(fabrica.consulta("consultar_carga_academica",
                "Consulta la carga académica activa de un estudiante usando boleta y periodo de tipo texto. Devuelve sus materias inscritas, grupo, profesor y cupo, complementados con las evaluaciones disponibles del intento más alto de cada grupo-materia. Conserva las materias que todavía no tienen evaluaciones.",
                args -> cargaAcademicaService.findByBoletaAndPeriodo(
                        (String) args.get("boleta"), (String) args.get("periodo"))));
    }
}
