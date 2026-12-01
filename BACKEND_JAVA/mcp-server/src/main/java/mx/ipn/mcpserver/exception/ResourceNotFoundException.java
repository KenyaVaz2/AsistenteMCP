package mx.ipn.mcpserver.exception;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message){
        super("NO_ENCONTRADO", message);
    }

    public ResourceNotFoundException(String codigo, String message){
        super(codigo, message);
    }
}
