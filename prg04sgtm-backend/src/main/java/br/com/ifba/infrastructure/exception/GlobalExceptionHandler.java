package br.com.ifba.infrastructure.exception;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Manipulador global de exceções da API REST.
 * Garante respostas consistentes de erro em formato JSON.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Value("${server.error.include-exception:false}")
    private boolean printStackTrace;

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponseDto> handleBusinessException(BusinessException ex) {
        HttpStatus status = recursoNaoEncontrado(ex.getMessage())
                ? HttpStatus.NOT_FOUND
                : HttpStatus.BAD_REQUEST;
        return construirMensagemDeErro(status, ex.getMessage(), ex, List.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDto> handleIllegalArgument(IllegalArgumentException ex) {
        HttpStatus status = recursoNaoEncontrado(ex.getMessage())
                && !"Erro: Usuário não encontrado.".equals(ex.getMessage())
                ? HttpStatus.NOT_FOUND
                : HttpStatus.BAD_REQUEST;
        return construirMensagemDeErro(status, ex.getMessage(), ex, List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDto> handleValidationExceptions(MethodArgumentNotValidException ex) {
        List<String> erros = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .toList();

        return construirMensagemDeErro(
                HttpStatus.BAD_REQUEST,
                "Um ou mais campos contêm valores inválidos.",
                ex,
                erros);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDto> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String mensagem = "Parâmetro '" + ex.getName() + "' inválido";
        return construirMensagemDeErro(HttpStatus.BAD_REQUEST, mensagem, ex, List.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDto> handleMessageNotReadable(HttpMessageNotReadableException ex) {
        log.warn("Requisição com corpo JSON inválido.", ex);
        return construirMensagemDeErro(
                HttpStatus.BAD_REQUEST,
                "O corpo da requisição contém JSON inválido.",
                ex,
                List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDto> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.warn("Violação de integridade de dados na API: {}", ex.getMostSpecificCause().getMessage());
        return construirMensagemDeErro(
                HttpStatus.CONFLICT,
                "Violação de integridade de dados: registro duplicado ou referência inválida.",
                ex,
                List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDto> handleGeneralException(Exception ex) {
        log.error("Erro interno não tratado na API", ex);
        return construirMensagemDeErro(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno do servidor",
                ex,
                List.of());
    }

    private ResponseEntity<ErrorResponseDto> construirMensagemDeErro(
            HttpStatus status,
            String mensagem,
            Exception exception,
            List<String> detalhes) {
        String stacktrace = null;
        if (printStackTrace && exception != null) {
            StringWriter writer = new StringWriter();
            exception.printStackTrace(new PrintWriter(writer));
            stacktrace = writer.toString();
        }
        ErrorResponseDto error = new ErrorResponseDto(
                status.value(),
                status.getReasonPhrase(),
                mensagem,
                detalhes,
                stacktrace);
        return ResponseEntity.status(status).body(error);
    }

    private boolean recursoNaoEncontrado(String mensagem) {
        if (mensagem == null) {
            return false;
        }
        String normalized = mensagem.toLowerCase();
        return normalized.contains("não encontrado")
                || normalized.contains("nao encontrado")
                || normalized.contains("não existe")
                || normalized.contains("nao existe")
                || normalized.contains("inexistente")
                || normalized.contains("not found");
    }
}
