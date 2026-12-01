package mx.ipn.mcpserver.exception;

/** Operacion no permitida porque existe informacion relacionada. */
public class IntegridadReferencialException extends BusinessException {

    public IntegridadReferencialException(String codigo, String message){
        super(codigo, message);
    }
}
