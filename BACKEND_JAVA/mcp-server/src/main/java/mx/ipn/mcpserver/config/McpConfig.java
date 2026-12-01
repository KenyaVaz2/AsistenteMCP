package mx.ipn.mcpserver.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import mx.ipn.mcpserver.tool.ProveedorDeTools;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Configuration
public class McpConfig {

    /**
     * El JsonMapper MCP de Spring AI descarta los null dentro de mapas, lo que
     * alteraria el objeto libre "detalles" de registrar_evaluacion.
     */
    @Bean
    public static BeanPostProcessor conservarNulosEnArgumentosMcp() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String nombre) {
                if ("mcpServerJsonMapper".equals(nombre) && bean instanceof JsonMapper mapper) {
                    return mapper.rebuild()
                            .changeDefaultPropertyInclusion(inclusion ->
                                    inclusion.withContentInclusion(JsonInclude.Include.ALWAYS))
                            .build();
                }
                return bean;
            }
        };
    }

    /** Spring AI registra en el servidor MCP todas las especificaciones de esta lista. */
    @Bean
    public List<SyncToolSpecification> herramientasMcp(List<ProveedorDeTools> proveedores) {
        return proveedores.stream()
                .flatMap(proveedor -> proveedor.tools().stream())
                .toList();
    }
}
