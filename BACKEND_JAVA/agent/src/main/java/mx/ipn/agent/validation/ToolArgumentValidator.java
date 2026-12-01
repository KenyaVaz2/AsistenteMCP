package mx.ipn.agent.validation;

import lombok.RequiredArgsConstructor;
import mx.ipn.agent.dto.McpToolInfo;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Valida los argumentos generados por el modelo antes de llamar a una tool. */
@Component
@RequiredArgsConstructor
public class ToolArgumentValidator {

    /**
     * Identificadores que deben venir escritos por el usuario, para que el modelo
     * no los invente: los de las escrituras y el ID interno del estudiante.
     */
    private static final Map<String, List<String>> IDENTIFICADORES_EXPLICITOS = Map.of(
            "consultar_historial", List.of("estudianteId"),
            "consultar_evaluaciones", List.of("estudianteId"),
            "registrar_estudiante", List.of("boleta"),
            "actualizar_estudiante", List.of("boleta"),
            "eliminar_estudiante", List.of("boleta"),
            "registrar_evaluacion", List.of(
                    "estudianteId", "grupoMateriaId", "materiaId", "grupoId", "profesorId"));

    private static final Pattern ANIO_DE_PERIODO = Pattern.compile("^\\s*\\d{4}(?=-)");

    private final ArgumentSchemaMatcher matcher;
    private final JsonMapper jsonMapper;

    /** Devuelve la lista de errores; vacia si la tool se puede ejecutar. */
    public List<String> validar(McpToolInfo tool, JsonNode argumentos, String mensajeUsuario) {
        if (!argumentos.isObject()) {
            return List.of("Los argumentos deben ser un objeto JSON.");
        }

        JsonNode esquema = jsonMapper.valueToTree(tool.getInputSchema());
        JsonNode propiedades = esquema.get("properties");
        if (propiedades == null) {
            return List.of("No se pudo validar el esquema de parámetros de la herramienta.");
        }

        List<String> errores = new ArrayList<>();

        //required limita la presencia; el esquema de cada propiedad decide si admite null
        for (JsonNode requerido : esquema.path("required").values()) {
            String nombre = requerido.stringValue();
            if (!argumentos.has(nombre)) {
                String descripcion = propiedades.path(nombre).path("description").stringValue("");
                errores.add("Falta el dato requerido " + nombre
                        + (descripcion.isEmpty() ? "" : " (" + descripcion + ")") + ".");
            }
        }

        for (Map.Entry<String, JsonNode> argumento : argumentos.properties()) {
            JsonNode definicion = propiedades.get(argumento.getKey());
            if (definicion == null) {
                errores.add("El modelo incluyó un parámetro que no pertenece al esquema.");
            } else if (!cumplePropiedad(esquema, argumento.getKey(), definicion, argumento.getValue())) {
                errores.add("El dato " + argumento.getKey()
                        + " no cumple el esquema de tipos y restricciones declarado.");
            }
        }

        if (errores.isEmpty() && !matcher.cumple(argumentos, esquema)) {
            errores.add("Los argumentos no cumplen las restricciones del esquema MCP.");
        }

        if (errores.isEmpty()) {
            for (String nombre : IDENTIFICADORES_EXPLICITOS.getOrDefault(tool.getName(), List.of())) {
                if (!loEscribioElUsuario(argumentos.path(nombre).asString(""), mensajeUsuario)) {
                    errores.add("Indica explícitamente el dato " + nombre + " en tu solicitud.");
                }
            }
            if (argumentos.has("periodo")
                    && !mencionaElAnio(argumentos.path("periodo").asString(""), mensajeUsuario)) {
                errores.add("Indica explícitamente el dato periodo en tu solicitud.");
            }
        }

        return errores;
    }

    //El periodo puede expresarse en lenguaje natural, pero el año debe venir del usuario
    private boolean mencionaElAnio(String periodo, String mensaje) {
        Matcher anio = ANIO_DE_PERIODO.matcher(periodo);
        return !anio.find()
                || Pattern.compile("(?<!\\d)" + anio.group() + "(?!\\d)").matcher(mensaje).find();
    }

    //Valida una propiedad conservando las definiciones del esquema raiz (para $ref)
    private boolean cumplePropiedad(JsonNode esquema, String nombre, JsonNode definicion, JsonNode valor) {
        ObjectNode envoltura = jsonMapper.createObjectNode();
        envoltura.putObject("properties").set(nombre, definicion);
        for (String definiciones : List.of("$defs", "definitions")) {
            if (esquema.has(definiciones)) {
                envoltura.set(definiciones, esquema.get(definiciones));
            }
        }
        return matcher.cumple(jsonMapper.createObjectNode().set(nombre, valor), envoltura);
    }

    private boolean loEscribioElUsuario(String identificador, String mensaje) {
        String valor = identificador.strip();
        if (valor.isEmpty()) {
            return false;
        }
        //Debe aparecer completo: no como parte de otro numero, periodo o decimal
        Pattern literal = Pattern.compile(
                "(?<![\\p{L}\\p{N}_-])(?<!\\p{N}[.,])" + Pattern.quote(valor)
                        + "(?![\\p{L}\\p{N}_-])(?![.,]\\p{N})",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        return literal.matcher(mensaje).find();
    }
}
