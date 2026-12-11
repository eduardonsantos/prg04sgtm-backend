package br.com.ifba.boleto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.com.ifba.boleto.dto.ValorAtualizadoBoletoDto;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.service.BoletoValorService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class BoletoValorServiceTest {

    private BoletoValorService service;

    @BeforeEach
    void setUp() {
        service = new BoletoValorService();
        ReflectionTestUtils.setField(service, "multaPercentual", new BigDecimal("2.00"));
        ReflectionTestUtils.setField(service, "jurosMensalPercentual", new BigDecimal("1.00"));
    }

    private BoletosPrefeitura boleto(String valor, LocalDate vencimento) {
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        boleto.setId(1L);
        boleto.setValorBoleto(new BigDecimal(valor));
        boleto.setDataVencimento(vencimento);
        boleto.setStatus("VENCIDO");
        return boleto;
    }

    @Test
    void calculaMultaUnicaEJurosProRataDia() {
        ValorAtualizadoBoletoDto valor = service.calcular(
                boleto("100.00", LocalDate.now().minusDays(10)));

        assertEquals(10, valor.getDiasAtraso());
        assertEquals(new BigDecimal("100.00"), valor.getValorOriginal());
        assertEquals(new BigDecimal("2.00"), valor.getMulta());
        // 1% ao mes / 30 dias * 10 dias = 0,3333... -> 0,33
        assertEquals(new BigDecimal("0.33"), valor.getJuros());
        assertEquals(new BigDecimal("102.33"), valor.getValorTotal());
    }

    @Test
    void boletoEmDiaNaoTemEncargos() {
        ValorAtualizadoBoletoDto valor = service.calcular(
                boleto("100.00", LocalDate.now().plusDays(5)));

        assertEquals(0, valor.getDiasAtraso());
        assertEquals(new BigDecimal("0.00"), valor.getMulta());
        assertEquals(new BigDecimal("0.00"), valor.getJuros());
        assertEquals(new BigDecimal("100.00"), valor.getValorTotal());
    }
}
