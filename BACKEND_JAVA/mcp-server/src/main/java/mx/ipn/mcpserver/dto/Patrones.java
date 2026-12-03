package mx.ipn.mcpserver.dto;

/** Expresiones regulares compartidas por las validaciones de los DTO de entrada. */
public final class Patrones {

    /** Al menos un caracter que no sea espacio (para campos opcionales). */
    public static final String NO_VACIO = "(?sU).*\\S.*";

    /** Sin caracteres de control. */
    public static final String SIN_CONTROL = "\\P{Cc}*";

    public static final String PERIODO = "[0-9]{4}-[12]";
    public static final String CLAVE = "[\\p{L}\\p{N}_-]+";

    public static String limpiar(String valor) {
        return valor == null || valor.codePoints().anyMatch(Character::isISOControl) ? valor : valor.strip();
    }

    private Patrones() {
    }
}
