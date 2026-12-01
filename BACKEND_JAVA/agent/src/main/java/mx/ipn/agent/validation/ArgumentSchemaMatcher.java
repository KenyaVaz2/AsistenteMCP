package mx.ipn.agent.validation;

import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.Map;
import java.util.Set;

/**
 * Valida argumentos contra el JSON Schema de MCP. La validacion la realiza
 * networknt; antes se rechaza (fail closed) cualquier esquema que use palabras
 * clave no previstas o referencias externas.
 */
@Component
public class ArgumentSchemaMatcher {

    private static final int PROFUNDIDAD_MAXIMA = 64;

    private static final Set<String> PALABRAS_SOPORTADAS = Set.of(
            "$schema", "$id", "$defs", "definitions", "$ref", "$comment",
            "title", "description", "default", "examples", "deprecated", "readOnly", "writeOnly", "format",
            "type", "anyOf", "oneOf", "allOf", "not", "enum", "const",
            "properties", "required", "additionalProperties", "minProperties", "maxProperties",
            "items", "prefixItems", "minItems", "maxItems", "uniqueItems",
            "minLength", "maxLength", "pattern",
            "minimum", "maximum", "exclusiveMinimum", "exclusiveMaximum", "multipleOf");

    private final SchemaRegistry registro =
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);

    public boolean cumple(JsonNode valor, JsonNode esquema) {
        try {
            return soportado(esquema, 0) && registro.getSchema(esquema).validate(valor).isEmpty();
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private boolean soportado(JsonNode esquema, int profundidad) {
        if (profundidad > PROFUNDIDAD_MAXIMA) {
            return false;
        }
        if (esquema.isBoolean()) {
            return true;
        }
        if (!esquema.isObject()) {
            return false;
        }
        for (Map.Entry<String, JsonNode> propiedad : esquema.properties()) {
            if (!PALABRAS_SOPORTADAS.contains(propiedad.getKey())) {
                return false;
            }
            JsonNode contenido = propiedad.getValue();
            boolean valido = switch (propiedad.getKey()) {
                case "$ref" -> esReferenciaLocal(contenido);
                case "anyOf", "oneOf", "allOf", "prefixItems" -> contenido.isArray()
                        && contenido.valueStream().allMatch(rama -> soportado(rama, profundidad + 1));
                case "not", "items", "additionalProperties" -> soportado(contenido, profundidad + 1);
                case "properties", "$defs", "definitions" -> contenido.isObject()
                        && contenido.valueStream().allMatch(hijo -> soportado(hijo, profundidad + 1));
                default -> true;
            };
            if (!valido) {
                return false;
            }
        }
        return true;
    }

    private boolean esReferenciaLocal(JsonNode referencia) {
        return referencia.isString()
                && (referencia.stringValue().equals("#") || referencia.stringValue().startsWith("#/"));
    }
}
