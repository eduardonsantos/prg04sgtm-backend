package br.com.ifba.infrastructure.exception;

import java.io.Serial;

/**
 * Exceção para recursos inexistentes ou inativos. Mapeada para HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException() {
        super();
    }

    public ResourceNotFoundException(final String message) {
        super(message);
    }

    public ResourceNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
