package br.com.ifba.boleto.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de requisição para atualização de status de Boleto.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BoletoStatusRequestDto {

    @NotBlank(message = "O status é obrigatório")
    @Pattern(regexp = "PENDENTE|PAGO|VENCIDO", message = "O status deve ser: PENDENTE, PAGO ou VENCIDO")
    @JsonProperty(value = "status")
    private String status;
}
