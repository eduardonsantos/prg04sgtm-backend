package br.com.ifba.boleto.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Valores de um boleto em aberto já com multa e juros de atraso.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ValorAtualizadoBoletoDto {

    private Long boletoId;

    private BigDecimal valorOriginal;

    private BigDecimal multa;

    private BigDecimal juros;

    private BigDecimal valorTotal;

    private long diasAtraso;

    private LocalDate dataVencimento;

    private String status;
}
