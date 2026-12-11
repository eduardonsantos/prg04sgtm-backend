package br.com.ifba.boleto.service;

import br.com.ifba.boleto.dto.ValorAtualizadoBoletoDto;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Calcula multa e juros de boleto vencido.
 *
 * <p>Multa única de 2% sobre o valor original e juros simples de 1% ao mês,
 * proporcionais aos dias de atraso (mês de 30 dias). Percentuais configuráveis
 * em application.properties.</p>
 */
@Service
public class BoletoValorService {

    private static final BigDecimal CEM = new BigDecimal("100");

    private static final BigDecimal DIAS_NO_MES = new BigDecimal("30");

    @Value("${boleto.multa-percentual:2.00}")
    private BigDecimal multaPercentual;

    @Value("${boleto.juros-mensal-percentual:1.00}")
    private BigDecimal jurosMensalPercentual;

    public ValorAtualizadoBoletoDto calcular(final BoletosPrefeitura boleto) {
        BigDecimal valorOriginal = boleto.getValorBoleto().setScale(2, RoundingMode.HALF_EVEN);
        long diasAtraso = diasDeAtraso(boleto.getDataVencimento());

        BigDecimal multa = BigDecimal.ZERO.setScale(2);
        BigDecimal juros = BigDecimal.ZERO.setScale(2);

        if (diasAtraso > 0) {
            multa = valorOriginal.multiply(multaPercentual)
                    .divide(CEM, 2, RoundingMode.HALF_EVEN);

            BigDecimal jurosPorDia = valorOriginal.multiply(jurosMensalPercentual)
                    .divide(CEM, 10, RoundingMode.HALF_EVEN)
                    .divide(DIAS_NO_MES, 10, RoundingMode.HALF_EVEN);
            juros = jurosPorDia.multiply(BigDecimal.valueOf(diasAtraso))
                    .setScale(2, RoundingMode.HALF_EVEN);
        }

        BigDecimal total = valorOriginal.add(multa).add(juros)
                .setScale(2, RoundingMode.HALF_EVEN);

        return ValorAtualizadoBoletoDto.builder()
                .boletoId(boleto.getId())
                .valorOriginal(valorOriginal)
                .multa(multa)
                .juros(juros)
                .valorTotal(total)
                .diasAtraso(diasAtraso)
                .dataVencimento(boleto.getDataVencimento())
                .status(boleto.getStatus())
                .build();
    }

    private long diasDeAtraso(final LocalDate dataVencimento) {
        if (dataVencimento == null || !LocalDate.now().isAfter(dataVencimento)) {
            return 0;
        }
        return ChronoUnit.DAYS.between(dataVencimento, LocalDate.now());
    }
}
