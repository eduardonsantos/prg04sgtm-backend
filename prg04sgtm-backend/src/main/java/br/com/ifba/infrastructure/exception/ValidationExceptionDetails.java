package br.com.ifba.infrastructure.exception;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidationExceptionDetails {

    private LocalDateTime timestamp;
    private int status;
    private String title;
    private String details;
    private String developerMessage;
    private String fields;
    private String fieldsMessage;
}
