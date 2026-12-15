package br.com.ifba.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.ifba.infrastructure.util.DiaUtil;
import br.com.ifba.infrastructure.util.DiaUtilService;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DiaUtilServiceTest {

    @AfterEach
    void limparFeriados() {
        DiaUtil.configurarFeriados(Set.of());
    }

    @Test
    void mantemDataQueJaEhDiaUtil() {
        DiaUtilService service = new DiaUtilService("", "");
        LocalDate sexta = LocalDate.of(2026, 12, 11);
        assertEquals(sexta, service.proximoDiaUtil(sexta));
    }

    @Test
    void prorrogaSabadoEDomingoParaSegunda() {
        DiaUtilService service = new DiaUtilService("", "");
        LocalDate segunda = LocalDate.of(2026, 12, 14);
        assertEquals(segunda, service.proximoDiaUtil(LocalDate.of(2026, 12, 12)));
        assertEquals(segunda, service.proximoDiaUtil(LocalDate.of(2026, 12, 13)));
    }

    @Test
    void prorrogaFeriadosConfigurados() {
        DiaUtilService service = new DiaUtilService("2026-12-14, 2026-12-15", "");
        assertEquals(LocalDate.of(2026, 12, 16),
                service.proximoDiaUtil(LocalDate.of(2026, 12, 12)));
    }

    @Test
    void devolveNuloParaDataNula() {
        DiaUtilService service = new DiaUtilService("", "");
        assertNull(service.proximoDiaUtil(null));
    }

    @Test
    void calculaPascoaDe2026E2027() {
        assertEquals(LocalDate.of(2026, 4, 5), DiaUtil.pascoa(2026));
        assertEquals(LocalDate.of(2027, 3, 28), DiaUtil.pascoa(2027));
    }

    @Test
    void calculaFeriadosMoveisDe2027() {
        Set<LocalDate> moveis = DiaUtil.feriadosMoveis(2027);
        assertTrue(moveis.contains(LocalDate.of(2027, 2, 8)), "Segunda de Carnaval");
        assertTrue(moveis.contains(LocalDate.of(2027, 2, 9)), "Terça de Carnaval");
        assertTrue(moveis.contains(LocalDate.of(2027, 3, 26)), "Sexta-feira Santa");
        assertTrue(moveis.contains(LocalDate.of(2027, 5, 27)), "Corpus Christi");
        assertEquals(4, moveis.size());
    }

    @Test
    void consideraFeriadosNacionaisEFeriadoEstadualDaBahia() {
        DiaUtilService service = new DiaUtilService("", "");

        assertFalse(service.ehDiaUtil(LocalDate.of(2026, 1, 1)), "Confraternização Universal");
        assertFalse(service.ehDiaUtil(LocalDate.of(2026, 4, 21)), "Tiradentes");
        assertFalse(service.ehDiaUtil(LocalDate.of(2026, 5, 1)), "Dia do Trabalho");
        assertFalse(service.ehDiaUtil(LocalDate.of(2026, 7, 2)), "Independência da Bahia");
        assertFalse(service.ehDiaUtil(LocalDate.of(2026, 9, 7)), "Independência do Brasil");
        assertFalse(service.ehDiaUtil(LocalDate.of(2026, 11, 20)), "Consciência Negra");
        assertFalse(service.ehDiaUtil(LocalDate.of(2026, 12, 25)), "Natal");
    }

    @Test
    void prorrogaVencimentoQueCaiEmFeriadoNacional() {
        DiaUtilService service = new DiaUtilService("", "");
        // 21/04/2026 (terça) é Tiradentes.
        assertEquals(LocalDate.of(2026, 4, 22),
                service.proximoDiaUtil(LocalDate.of(2026, 4, 21)));
    }

    @Test
    void prorrogaVencimentoQueCaiEmFeriadoEstadual() {
        DiaUtilService service = new DiaUtilService("", "");
        // 02/07/2026 (quinta) é feriado estadual na Bahia.
        assertEquals(LocalDate.of(2026, 7, 3),
                service.proximoDiaUtil(LocalDate.of(2026, 7, 2)));
    }

    @Test
    void prorrogaVencimentoQueCaiNaTercaDeCarnavalDe2027() {
        DiaUtilService service = new DiaUtilService("", "");
        assertEquals(LocalDate.of(2027, 2, 10),
                service.proximoDiaUtil(LocalDate.of(2027, 2, 9)));
    }

    @Test
    void aplicaFeriadosMunicipaisEmTodosOsAnos() {
        DiaUtilService service = new DiaUtilService("", "06-13,09-18");

        assertFalse(service.ehDiaUtil(LocalDate.of(2026, 9, 18)), "Municipal em 2026");
        assertFalse(service.ehDiaUtil(LocalDate.of(2025, 9, 18)), "Municipal em 2025");
        assertEquals(LocalDate.of(2026, 9, 21),
                service.proximoDiaUtil(LocalDate.of(2026, 9, 18)));
    }

    @Test
    void semFeriadosMunicipaisNaoAdicionaDatas() {
        DiaUtilService service = new DiaUtilService("", "");

        assertTrue(service.ehDiaUtil(LocalDate.of(2026, 9, 18)));
    }

    @Test
    void aplicaFeriadosMunicipaisDeCentralBa() {
        DiaUtilService service = new DiaUtilService("", "05-06,08-12");

        assertFalse(service.ehDiaUtil(LocalDate.of(2027, 5, 6)), "05-06 municipal");
        assertEquals(LocalDate.of(2027, 5, 7),
                service.proximoDiaUtil(LocalDate.of(2027, 5, 6)));

        assertFalse(service.ehDiaUtil(LocalDate.of(2027, 8, 12)), "08-12 municipal");
        assertEquals(LocalDate.of(2027, 8, 13),
                service.proximoDiaUtil(LocalDate.of(2027, 8, 12)));
    }

    @Test
    void rejeitaFeriadoMunicipalComFormatoInvalido() {
        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> new DiaUtilService("", "2026-06-13"));

        assertTrue(erro.getMessage().contains("MM-dd"));
    }
}
