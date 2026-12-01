package mx.ipn.mcpserver.dto;

/** Expresiones regulares compartidas por las validaciones de los DTO de entrada. */
public final class Patrones {

    /** Al menos un caracter que no sea espacio (para campos opcionales). */
    public static final String NO_VACIO = "(?sU).*\\S.*";

    /** Sin caracteres de control. */
    public static final String SIN_CONTROL = "\\P{Cc}*";

    private Patrones() {
    }
}
