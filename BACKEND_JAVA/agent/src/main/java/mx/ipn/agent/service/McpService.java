package mx.ipn.agent.service;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Implementation;
import io.modelcontextprotocol.spec.McpSchema.ListToolsResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import mx.ipn.agent.config.McpProperties;
import mx.ipn.agent.dto.McpToolInfo;
import mx.ipn.agent.exception.IntegracionException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Cliente MCP (Streamable HTTP). Se conecta en la primera solicitud. */
@Service
@RequiredArgsConstructor
public class McpService {

    private final McpProperties propiedades;
    private final JsonMapper jsonMapper;

    private McpSyncClient cliente;

    public List<McpToolInfo> listTools() {
        return ejecutar(mcp -> {
            List<McpToolInfo> tools = new ArrayList<>();
            String cursor = null;
            do {
                ListToolsResult pagina = cursor == null ? mcp.listTools() : mcp.listTools(cursor);
                pagina.tools().forEach(tool ->
                        tools.add(new McpToolInfo(tool.name(), tool.description(), tool.inputSchema())));
                cursor = pagina.nextCursor();
            } while (cursor != null);
            return tools;
        });
    }

    /** Devuelve el resultado estructurado o, en su defecto, el texto de la herramienta. */
    public String callTool(String nombre, Map<String, Object> argumentos) {
        CallToolResult resultado = ejecutar(mcp ->
                mcp.callTool(CallToolRequest.builder(nombre).arguments(argumentos).build()));

        if (Boolean.TRUE.equals(resultado.isError())) {
            throw new IntegracionException("La herramienta MCP devolvió un error.");
        }
        if (resultado.structuredContent() != null) {
            return jsonMapper.writeValueAsString(resultado.structuredContent());
        }
        return resultado.content().stream()
                .filter(TextContent.class::isInstance)
                .map(contenido -> ((TextContent) contenido).text())
                .collect(Collectors.joining(System.lineSeparator()));
    }

    private <T> T ejecutar(Function<McpSyncClient, T> operacion) {
        McpSyncClient actual = null;
        try {
            actual = obtenerCliente();
            return operacion.apply(actual);
        } catch (RuntimeException ex) {
            descartar(actual); //la siguiente solicitud vuelve a conectar
            throw new IntegracionException("Falló la comunicación con el servidor MCP.", ex);
        }
    }

    private synchronized McpSyncClient obtenerCliente() {
        if (cliente == null) {
            String token = propiedades.getToken().strip();
            if (token.isEmpty()) {
                throw new IllegalStateException("Falta configurar MCP_AUTH_TOKEN.");
            }
            URI url = propiedades.getServerUrl();
            HttpClientStreamableHttpTransport transporte = HttpClientStreamableHttpTransport
                    .builder(url.getScheme() + "://" + url.getRawAuthority())
                    .endpoint(url.getRawPath())
                    .requestBuilder(HttpRequest.newBuilder().header("Authorization", "Bearer " + token))
                    //conserva los null de los argumentos y de los esquemas
                    .jsonMapper(new JacksonMcpJsonMapper(JsonMapper.builder().build()))
                    .build();
            McpSyncClient nuevo = McpClient.sync(transporte)
                    .clientInfo(Implementation.builder("AcademicAgent", "1.0.0").build())
                    .requestTimeout(propiedades.getTimeout())
                    .initializationTimeout(propiedades.getTimeout())
                    .build();
            try {
                nuevo.initialize();
            } catch (RuntimeException ex) {
                nuevo.close();
                throw ex;
            }
            cliente = nuevo;
        }
        return cliente;
    }

    private synchronized void descartar(McpSyncClient fallido) {
        if (fallido != null && cliente == fallido) {
            cliente = null;
            fallido.close();
        }
    }

    @PreDestroy
    public synchronized void cerrar() {
        if (cliente != null) {
            cliente.closeGracefully();
            cliente = null;
        }
    }
}
