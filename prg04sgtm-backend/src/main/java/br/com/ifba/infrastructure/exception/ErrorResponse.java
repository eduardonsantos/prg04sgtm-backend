package br.com.ifba.infrastructure.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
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

    @JsonProperty(value = "status")
    private int status;

    @JsonProperty(value = "message")
    private String message;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "stacktrace")
    private String stacktrace;

    public ErrorResponse(final int status, final String message) {
        this.status = status;
        this.message = message;
    }
}
