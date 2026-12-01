package mx.ipn.agent.exception;

import lombok.Getter;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.TimeoutException;

/** Fallo al comunicarse con Ollama o con el servidor MCP. */
@Getter
public class IntegracionException extends RuntimeException {

    private final boolean tiempoAgotado;

    public IntegracionException(String message) {
        super(message);
        this.tiempoAgotado = false;
    }

    public IntegracionException(String message, Throwable cause) {
        super(message, cause);
        this.tiempoAgotado = esPorTiempo(cause);
    }

    private static boolean esPorTiempo(Throwable causa) {
        for (Throwable actual = causa; actual != null; actual = actual.getCause()) {
            if (actual instanceof TimeoutException || actual instanceof HttpTimeoutException
                    || actual instanceof SocketTimeoutException) {
                return true;
            }
        }
        return false;
    }
}
