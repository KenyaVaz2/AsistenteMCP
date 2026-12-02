package mx.ipn.mcpserver.exception;

/** El archivo supera el tamano maximo permitido. */
public class ArchivoDemasiadoGrandeException extends BusinessException {

    public ArchivoDemasiadoGrandeException(String message){
        super("ARCHIVO_DEMASIADO_GRANDE", message);
    }
}
