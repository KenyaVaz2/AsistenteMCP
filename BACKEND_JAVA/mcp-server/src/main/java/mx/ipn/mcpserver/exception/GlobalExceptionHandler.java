package mx.ipn.mcpserver.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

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

    @ExceptionHandler(PersistenciaException.class)
    public ProblemDetail persistencia(PersistenciaException ex) {
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, ex);
    }

    private ProblemDetail problema(HttpStatus status, BusinessException ex) {
        ProblemDetail detalle = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        detalle.setProperty("codigo", ex.getCodigo());
        return detalle;
    }
}
