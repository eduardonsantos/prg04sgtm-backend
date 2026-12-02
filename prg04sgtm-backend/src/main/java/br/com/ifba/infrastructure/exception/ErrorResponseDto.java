package br.com.ifba.infrastructure.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para padronização de respostas de erro na API REST.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ErrorResponseDto {

    @JsonProperty(value = "timestamp")
    private LocalDateTime timestamp;

    @JsonProperty(value = "status")
    private int status;

    @JsonProperty(value = "erro")
    private String erro;

    @JsonProperty(value = "mensagem")
    private String mensagem;

    @JsonProperty(value = "detalhes")
    private List<String> detalhes;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "stacktrace")
    private String stacktrace;

    public ErrorResponseDto(int status, String erro, String mensagem) {
        this(LocalDateTime.now(), status, erro, mensagem, List.of(), null);
    }

    public ErrorResponseDto(int status, String erro, String mensagem, List<String> detalhes) {
        this(LocalDateTime.now(), status, erro, mensagem, detalhes, null);
    }

    public ErrorResponseDto(
            int status,
            String erro,
            String mensagem,
            List<String> detalhes,
            String stacktrace) {
        this(LocalDateTime.now(), status, erro, mensagem, detalhes, stacktrace);
    }
}
