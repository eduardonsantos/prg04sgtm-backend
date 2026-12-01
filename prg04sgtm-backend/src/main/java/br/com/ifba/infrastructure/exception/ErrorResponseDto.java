package br.com.ifba.infrastructure.exception;

import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * DTO record para padronização de respostas de erro na API REST.
 */
public record ErrorResponseDto(
    LocalDateTime timestamp,
    int status,
    String erro,
    String mensagem,
    List<String> detalhes,
    @JsonInclude(JsonInclude.Include.NON_NULL)
    String stacktrace
) {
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
