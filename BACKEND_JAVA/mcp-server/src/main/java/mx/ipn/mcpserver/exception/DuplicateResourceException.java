package mx.ipn.mcpserver.exception;

public class DuplicateResourceException extends BusinessException {

    public DuplicateResourceException(String codigo, String message){
        super(codigo, message);
    }
}
