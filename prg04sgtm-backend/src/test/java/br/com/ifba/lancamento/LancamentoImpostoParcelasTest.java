package br.com.ifba.lancamento;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.com.ifba.lancamento.entity.LancamentoImposto;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LancamentoImpostoParcelasTest {

    private LancamentoImposto lancamento(String valorTotal) {
        LancamentoImposto lancamento = new LancamentoImposto();
        lancamento.setValorTotalCalculado(new BigDecimal(valorTotal));
        return lancamento;
    }

    private BigDecimal somaParcelas(LancamentoImposto lancamento) {
        return lancamento.getBoletos().stream()
                .map(boleto -> boleto.getValorBoleto())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void primeiraParcelaRecebeRestoDosCentavos() {
        LancamentoImposto lancamento = lancamento("100.00");

        lancamento.gerarBoletosPrefeitura(3, i -> String.format("%044d", i));

        List<BigDecimal> valores = lancamento.getBoletos().stream()
                .map(boleto -> boleto.getValorBoleto())
                .toList();
        assertEquals(new BigDecimal("33.34"), valores.get(0));
        assertEquals(new BigDecimal("33.33"), valores.get(1));
        assertEquals(new BigDecimal("33.33"), valores.get(2));
        assertEquals(new BigDecimal("100.00"), somaParcelas(lancamento));
    }

    @Test
    void somaExataEmSeisParcelas() {
        LancamentoImposto lancamento = lancamento("100.00");

        lancamento.gerarBoletosPrefeitura(6, i -> String.format("%044d", i));

        assertEquals(6, lancamento.getBoletos().size());
        assertEquals(new BigDecimal("16.70"), lancamento.getBoletos().get(0).getValorBoleto());
        assertEquals(new BigDecimal("100.00"), somaParcelas(lancamento));
    }

    @Test
    void umaParcelaRecebeOTotal() {
        LancamentoImposto lancamento = lancamento("123.45");

        lancamento.gerarBoletosPrefeitura(1, i -> String.format("%044d", i));

        assertEquals(1, lancamento.getBoletos().size());
        assertEquals(new BigDecimal("123.45"), lancamento.getBoletos().get(0).getValorBoleto());
    }

    @Test
    void dozeParcelasMantemSomaExata() {
        LancamentoImposto lancamento = lancamento("1000.00");

        lancamento.gerarBoletosPrefeitura(12, i -> String.format("%044d", i));

        assertEquals(12, lancamento.getBoletos().size());
        assertEquals(new BigDecimal("83.37"), lancamento.getBoletos().get(0).getValorBoleto());
        assertEquals(new BigDecimal("1000.00"), somaParcelas(lancamento));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "10.00", "99.99", "1234.56"})
    void somaSempreIgualAoTotal(String valorTotal) {
        LancamentoImposto lancamento = lancamento(valorTotal);

        for (int parcelas = 1; parcelas <= 12; parcelas++) {
            lancamento.gerarBoletosPrefeitura(parcelas, i -> String.format("%044d", i));
            assertEquals(new BigDecimal(valorTotal), somaParcelas(lancamento),
                    "Divergência para " + parcelas + " parcelas");
        }
    }
}
