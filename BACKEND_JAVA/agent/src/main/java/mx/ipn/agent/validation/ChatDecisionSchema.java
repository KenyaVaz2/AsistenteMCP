package mx.ipn.agent.validation;

import lombok.RequiredArgsConstructor;
import mx.ipn.agent.dto.McpToolInfo;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

/**
 * Construye el JSON Schema de la decision: una rama por herramienta (con su
 * inputSchema) y una rama sin ejecucion.
 */
@Component
@RequiredArgsConstructor
public class ChatDecisionSchema {

    private final JsonMapper jsonMapper;

    public ObjectNode crear(List<McpToolInfo> tools) {
        ObjectNode esquema = jsonMapper.createObjectNode();
        ArrayNode alternativas = esquema.putArray("anyOf");

        for (McpToolInfo tool : tools) {
            //valueToTree crea una copia: el inputSchema original no se modifica
            ObjectNode argumentos = jsonMapper.valueToTree(tool.getInputSchema());
            //Solo se pueden generar los parametros anunciados por MCP
            argumentos.put("additionalProperties", false);
            alternativas.add(rama(true, constante(tool.getName()), argumentos, tipo("null")));
        }

        //Pedir los datos faltantes debe ser una opcion valida para no inventarlos
        ObjectNode sinArgumentos = tipo("object");
        sinArgumentos.putObject("properties");
        sinArgumentos.put("additionalProperties", false);
        alternativas.add(rama(false, tipo("null"), sinArgumentos, tipo("string").put("minLength", 1)));

        return esquema;
    }

    private ObjectNode rama(boolean requiereTool, ObjectNode tool, ObjectNode argumentos, ObjectNode respuesta) {
        ObjectNode rama = tipo("object");
        ObjectNode propiedades = rama.putObject("properties");
        propiedades.putObject("requiresTool").put("const", requiereTool);
        propiedades.set("tool", tool);
        propiedades.set("arguments", argumentos);
        propiedades.set("response", respuesta);
        rama.putArray("required").add("requiresTool").add("tool").add("arguments").add("response");
        rama.put("additionalProperties", false);
        return rama;
    }

    private ObjectNode tipo(String nombre) {
        return jsonMapper.createObjectNode().put("type", nombre);
    }

    private ObjectNode constante(String valor) {
        return jsonMapper.createObjectNode().put("const", valor);
    }
}
