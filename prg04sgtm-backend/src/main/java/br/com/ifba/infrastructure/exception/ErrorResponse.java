package br.com.ifba.infrastructure.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resposta JSON padronizada para erros da API.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ErrorResponse {

    @JsonProperty(value = "timestamp")
    private LocalDateTime timestamp;

    @JsonProperty(value = "status")
    private int status;

    @JsonProperty(value = "message")
    private String message;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    @JsonProperty(value = "camposInvalidos")
    private Map<String, String> camposInvalidos;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "stacktrace")
    private String stacktrace;

    public ErrorResponse(final int status, final String message) {
        this.timestamp = LocalDateTime.now();
        this.status = status;
        this.message = message;
    }

    public ErrorResponse(final int status, final String message,
            final Map<String, String> camposInvalidos) {
        this(status, message);
        this.camposInvalidos = camposInvalidos;
    }
}
