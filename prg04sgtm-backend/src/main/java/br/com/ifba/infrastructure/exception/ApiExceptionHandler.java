package br.com.ifba.infrastructure.exception;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.beans.TypeMismatchException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Manipulador global de exceções da API REST.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @Value("${server.error.include-exception}")
    private boolean printStackTrace;

    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    public ResponseEntity<Object> handleAuthenticationException(
            final org.springframework.security.core.AuthenticationException exception,
            final WebRequest request) {
        logger.warn("Falha de autenticação: " + exception.getMessage());
        return construirMensagemDeErro(
                exception,
                "Credenciais inválidas.",
                HttpStatus.UNAUTHORIZED,
                request);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<Object> handleResourceNotFound(
            final ResourceNotFoundException exception,
            final WebRequest request) {
        logger.warn(exception.getMessage());
        return construirMensagemDeErro(
                exception,
                exception.getMessage(),
                HttpStatus.NOT_FOUND,
                request);
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<Object> handleBusinessException(
            final BusinessException exception,
            final WebRequest request) {
        logger.error(exception.getMessage(), exception);
        return construirMensagemDeErro(
                exception,
                exception.getMessage(),
                HttpStatus.BAD_REQUEST,
                request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleIllegalArgument(
            final IllegalArgumentException exception,
            final WebRequest request) {
        logger.error(exception.getMessage(), exception);
        return construirMensagemDeErro(
                exception,
                exception.getMessage(),
                HttpStatus.BAD_REQUEST,
                request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrityViolation(
            final DataIntegrityViolationException exception,
            final WebRequest request) {
        logger.error("Violação de integridade de dados.", exception);
        return construirMensagemDeErro(
                exception,
                "Violação de integridade de dados: registro duplicado ou referência inválida.",
                HttpStatus.CONFLICT,
                request);
    }

    @ExceptionHandler({ObjectOptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class})
    public ResponseEntity<Object> handleConflitoDeConcorrencia(
            final RuntimeException exception,
            final WebRequest request) {
        logger.error("Conflito de concorrência ao processar a requisição.", exception);
        return construirMensagemDeErro(
                exception,
                "O registro foi alterado por outra requisição. Tente novamente.",
                HttpStatus.CONFLICT,
                request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            final MethodArgumentNotValidException exception,
            final HttpHeaders headers,
            final HttpStatusCode status,
            final WebRequest request) {
        List<FieldError> fieldErrors = exception.getBindingResult().getFieldErrors();
        Map<String, String> camposInvalidos = fieldErrors.stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        fieldError -> fieldError.getDefaultMessage() != null
                                ? fieldError.getDefaultMessage()
                                : "valor inválido",
                        (primeiro, segundo) -> primeiro,
                        LinkedHashMap::new));

        return new ResponseEntity<>(
                new ErrorResponse(
                        HttpStatus.BAD_REQUEST.value(),
                        "Erro de validação nos campos informados.",
                        camposInvalidos),
                HttpStatus.BAD_REQUEST);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            final HttpMessageNotReadableException exception,
            final HttpHeaders headers,
            final HttpStatusCode status,
            final WebRequest request) {
        logger.error("Requisição com corpo JSON inválido.", exception);
        return construirMensagemDeErro(
                exception,
                "O corpo da requisição contém JSON inválido.",
                HttpStatus.BAD_REQUEST,
                request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            final TypeMismatchException exception,
            final HttpHeaders headers,
            final HttpStatusCode status,
            final WebRequest request) {
        logger.error("Parâmetro da requisição inválido.", exception);
        return construirMensagemDeErro(
                exception,
                "Parâmetro da requisição inválido.",
                HttpStatus.BAD_REQUEST,
                request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            final Exception exception,
            final Object body,
            final HttpHeaders headers,
            final HttpStatusCode statusCode,
            final WebRequest request) {
        logger.error("Erro não tratado na API.", exception);
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        String message = exception.getMessage() != null
                ? exception.getMessage()
                : "Erro interno do servidor.";
        return construirMensagemDeErro(exception, message, status, request);
    }

    private ResponseEntity<Object> construirMensagemDeErro(
            final Exception exception,
            final String message,
            final HttpStatus httpStatus,
            final WebRequest request) {
        ErrorResponse error = new ErrorResponse(httpStatus.value(), message);
        if (printStackTrace) {
            error.setStacktrace(ExceptionUtils.getStackTrace(exception));
        }
        return ResponseEntity.status(httpStatus).body(error);
    }
}
