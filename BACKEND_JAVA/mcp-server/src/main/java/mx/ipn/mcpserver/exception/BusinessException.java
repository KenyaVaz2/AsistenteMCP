package mx.ipn.mcpserver.exception;

import lombok.Getter;

/**
 * Excepcion base de las reglas de negocio. El mensaje es apto para mostrarse al
 * usuario final; el codigo es el que forma parte del contrato de las tools MCP.
 */
@Getter
public abstract class BusinessException extends RuntimeException {

    private final String codigo;

    protected BusinessException(String codigo, String message) {
        super(message);
        this.codigo = codigo;
    }

    protected BusinessException(String codigo, String message, Throwable cause) {
        super(message, cause);
        this.codigo = codigo;
    }
}
