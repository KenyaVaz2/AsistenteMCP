package mx.ipn.mcpserver.tool;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;

import java.util.List;

/** Grupo de tools MCP de un componente. config.McpConfig las registra en el servidor. */
public interface ProveedorDeTools {
    List<SyncToolSpecification> tools();
}
