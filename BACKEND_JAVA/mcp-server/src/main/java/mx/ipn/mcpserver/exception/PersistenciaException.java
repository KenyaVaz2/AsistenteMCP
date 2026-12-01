package mx.ipn.mcpserver.exception;

/**
 * Error inesperado de persistencia. La causa solo se conserva para los logs;
 * el mensaje no debe exponer SQL ni datos de conexion.
 */
public class PersistenciaException extends BusinessException {

    public PersistenciaException(String codigo, String message, Throwable cause){
        super(codigo, message, cause);
    }
}
