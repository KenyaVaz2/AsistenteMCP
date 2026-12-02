package mx.ipn.mcpserver.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** No se pudo enviar un correo. El mensaje no incluye credenciales ni detalles de SMTP. */
@Getter
public class CorreoException extends BusinessException {

    private final HttpStatus estado;

    public CorreoException(HttpStatus estado, String codigo, String message) {
        super(codigo, message);
        this.estado = estado;
    }

    public CorreoException(HttpStatus estado, String codigo, String message, Throwable cause) {
        super(codigo, message, cause);
        this.estado = estado;
    }
}
