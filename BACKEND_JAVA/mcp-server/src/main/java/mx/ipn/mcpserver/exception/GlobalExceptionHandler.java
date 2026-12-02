package mx.ipn.mcpserver.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Solo aplica a los Controllers REST de prueba. Las tools MCP tratan sus
 * excepciones en el paquete tool.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail noEncontrado(ResourceNotFoundException ex) {
        return problema(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler({DuplicateResourceException.class, IntegridadReferencialException.class})
    public ProblemDetail conflicto(BusinessException ex) {
        return problema(HttpStatus.CONFLICT, ex);
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail datosInvalidos(BadRequestException ex) {
        return problema(HttpStatus.BAD_REQUEST, ex);
    }

    @ExceptionHandler(ArchivoDemasiadoGrandeException.class)
    public ProblemDetail archivoDemasiadoGrande(ArchivoDemasiadoGrandeException ex) {
        return problema(HttpStatus.CONTENT_TOO_LARGE, ex);
    }

    //Limite del servidor (spring.servlet.multipart.max-file-size), antes de llegar al Service
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail archivoExcedeLimite(MaxUploadSizeExceededException ex) {
        ProblemDetail detalle = ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE,
                "El archivo excede el tamaño máximo permitido.");
        detalle.setProperty("codigo", "ARCHIVO_DEMASIADO_GRANDE");
        return detalle;
    }

    @ExceptionHandler(PersistenciaException.class)
    public ProblemDetail persistencia(PersistenciaException ex) {
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, ex);
    }

    @ExceptionHandler(CorreoException.class)
    public ProblemDetail correo(CorreoException ex) {
        return problema(ex.getEstado(), ex);
    }

    private ProblemDetail problema(HttpStatus status, BusinessException ex) {
        ProblemDetail detalle = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        detalle.setProperty("codigo", ex.getCodigo());
        return detalle;
    }
}
