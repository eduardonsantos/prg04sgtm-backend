package br.com.ifba.dashboard.dto;

import java.math.BigDecimal;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resumo financeiro para o painel do front-end.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DashboardResumoDto {

    private BigDecimal totalLancado;

    private BigDecimal totalArrecadado;

    private BigDecimal totalEmAberto;

    private BigDecimal totalVencido;

    private Map<String, Long> boletosPorStatus;
}
