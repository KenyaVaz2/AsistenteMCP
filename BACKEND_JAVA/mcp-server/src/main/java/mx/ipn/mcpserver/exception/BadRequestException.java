package mx.ipn.mcpserver.exception;

/** Datos de entrada invalidos. */
public class BadRequestException extends BusinessException {

    public BadRequestException(String message){
        super("DATOS_INVALIDOS", message);
    }

    public BadRequestException(String codigo, String message){
        super(codigo, message);
    }
}
