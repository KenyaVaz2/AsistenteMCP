package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import io.modelcontextprotocol.spec.McpSchema.ToolAnnotations;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Construye las tools MCP conservando el contrato del servidor original:
 * <ul>
 *   <li>El esquema de argumentos se lee de resources/mcp/{nombre}.json.</li>
 *   <li>El resultado se envia como texto JSON.</li>
 *   <li>Una consulta sin resultado devuelve contenido vacio.</li>
 *   <li>Un error inesperado devuelve isError sin detalles internos.</li>
 * </ul>
 * Las reglas y validaciones viven en los Services.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FabricaDeTools {

    private final JsonMapper jsonMapper;

    public SyncToolSpecification consulta(String nombre, String descripcion,
                                          Function<Map<String, Object>, Object> accion) {
        return crear(nombre, descripcion, null, accion);
    }

    public SyncToolSpecification escritura(String nombre, String descripcion, boolean destructiva,
                                           Function<Map<String, Object>, Object> accion) {
        ToolAnnotations anotaciones = ToolAnnotations.builder()
                .readOnlyHint(false)
                .destructiveHint(destructiva)
                .build();
        return crear(nombre, descripcion, anotaciones, accion);
    }

    /** Convierte los argumentos de la tool (o uno de ellos) al tipo requerido. */
    public <T> T convertir(Object valor, Class<T> tipo) {
        return jsonMapper.convertValue(valor, tipo);
    }

    private SyncToolSpecification crear(String nombre, String descripcion, ToolAnnotations anotaciones,
                                        Function<Map<String, Object>, Object> accion) {
        Tool.Builder tool = Tool.builder()
                .name(nombre)
                .description(descripcion)
                .inputSchema(leerEsquema(nombre));
        if (anotaciones != null) {
            tool.annotations(anotaciones);
        }
        return SyncToolSpecification.builder()
                .tool(tool.build())
                .callHandler((contexto, solicitud) -> ejecutar(nombre, solicitud.arguments(), accion))
                .build();
    }

    private CallToolResult ejecutar(String nombre, Map<String, Object> argumentos,
                                    Function<Map<String, Object>, Object> accion) {
        try {
            Object resultado = accion.apply(argumentos == null ? Map.of() : argumentos);
            return CallToolResult.builder()
                    .addTextContent(jsonMapper.writeValueAsString(resultado))
                    .build();
        } catch (ResourceNotFoundException ex) {
            return CallToolResult.builder().content(List.of()).build();
        } catch (RuntimeException ex) {
            //El detalle (SQL, conexion, stack trace) solo queda en el log del servidor
            log.error("Error al ejecutar la tool {}", nombre, ex);
            return CallToolResult.builder()
                    .addTextContent("An error occurred invoking '" + nombre + "'.")
                    .isError(true)
                    .build();
        }
    }

    private Map<String, Object> leerEsquema(String nombre) {
        try (InputStream esquema = new ClassPathResource("mcp/" + nombre + ".json").getInputStream()) {
            return jsonMapper.readValue(esquema, new TypeReference<>() {
            });
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo leer el esquema de la tool " + nombre, ex);
        }
    }
}
