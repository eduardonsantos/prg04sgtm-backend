package br.com.ifba.boleto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.com.ifba.boleto.dto.ValorAtualizadoBoletoDto;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.service.BoletoValorService;
import br.com.ifba.infrastructure.util.DiaUtil;
import br.com.ifba.infrastructure.util.DiaUtilService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class BoletoValorServiceTest {

    private BoletoValorService service;

    @BeforeEach
    void setUp() {
        service = new BoletoValorService(new DiaUtilService("", ""));
        ReflectionTestUtils.setField(service, "multaPercentual", new BigDecimal("2.00"));
        ReflectionTestUtils.setField(service, "jurosMensalPercentual", new BigDecimal("1.00"));
    }

    @AfterEach
    void limparFeriados() {
        DiaUtil.configurarFeriados(Set.of());
    }

    private BoletosPrefeitura boleto(String valor, LocalDate vencimento) {
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        boleto.setId(1L);
        boleto.setValorBoleto(new BigDecimal(valor));
        boleto.setDataVencimento(vencimento);
        boleto.setStatus("PENDENTE");
        return boleto;
    }

    @Test
    void calculaMultaUnicaEJurosProRataDia() {
        // 30/11/2026 é segunda-feira; referência 10/12/2026 => 10 dias de atraso.
        ValorAtualizadoBoletoDto valor = service.calcular(
                boleto("100.00", LocalDate.of(2026, 11, 30)),
                LocalDate.of(2026, 12, 10));

        assertEquals(10, valor.getDiasAtraso());
        assertEquals(new BigDecimal("100.00"), valor.getValorOriginal());
        assertEquals(new BigDecimal("2.00"), valor.getMulta());
        // 1% ao mes / 30 dias * 10 dias = 0,3333... -> 0,33
        assertEquals(new BigDecimal("0.33"), valor.getJuros());
        assertEquals(new BigDecimal("102.33"), valor.getValorTotal());
        assertEquals("VENCIDO", valor.getStatus());
    }

    @Test
    void boletoEmDiaNaoTemEncargos() {
        ValorAtualizadoBoletoDto valor = service.calcular(
                boleto("100.00", LocalDate.of(2026, 12, 10)),
                LocalDate.of(2026, 12, 9));

        assertEquals(0, valor.getDiasAtraso());
        assertEquals(new BigDecimal("0.00"), valor.getMulta());
        assertEquals(new BigDecimal("0.00"), valor.getJuros());
        assertEquals(new BigDecimal("100.00"), valor.getValorTotal());
    }

    @Test
    void vencimentoEmSabadoProrrogaParaSegundaFeira() {
        // 12/12/2026 é sábado; o vencimento efetivo passa a ser 14/12 (segunda).
        ValorAtualizadoBoletoDto naSegunda = service.calcular(
                boleto("100.00", LocalDate.of(2026, 12, 12)),
                LocalDate.of(2026, 12, 14));
        assertEquals(0, naSegunda.getDiasAtraso());
        assertEquals(new BigDecimal("0.00"), naSegunda.getMulta());

        ValorAtualizadoBoletoDto naTerca = service.calcular(
                boleto("100.00", LocalDate.of(2026, 12, 12)),
                LocalDate.of(2026, 12, 15));
        assertEquals(1, naTerca.getDiasAtraso());
        assertEquals(new BigDecimal("2.00"), naTerca.getMulta());
    }

    @Test
    void dataDePagamentoRetroativaIgnoraEncargos() {
        // Boleto vence em 10/12/2026, mas o pagamento retroativo é de 09/12.
        ValorAtualizadoBoletoDto valor = service.calcular(
                boleto("100.00", LocalDate.of(2026, 12, 10)),
                LocalDate.of(2026, 12, 9));

        assertEquals(0, valor.getDiasAtraso());
        assertEquals(new BigDecimal("0.00"), valor.getMulta());
        assertEquals(new BigDecimal("0.00"), valor.getJuros());
        assertEquals(new BigDecimal("100.00"), valor.getValorTotal());
    }
}
