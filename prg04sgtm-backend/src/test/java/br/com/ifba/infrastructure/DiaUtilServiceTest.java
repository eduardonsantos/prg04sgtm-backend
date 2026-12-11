package br.com.ifba.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
        DiaUtilService service = new DiaUtilService("");
        LocalDate sexta = LocalDate.of(2026, 12, 11);
        assertEquals(sexta, service.proximoDiaUtil(sexta));
    }

    @Test
    void prorrogaSabadoEDomingoParaSegunda() {
        DiaUtilService service = new DiaUtilService("");
        LocalDate segunda = LocalDate.of(2026, 12, 14);
        assertEquals(segunda, service.proximoDiaUtil(LocalDate.of(2026, 12, 12)));
        assertEquals(segunda, service.proximoDiaUtil(LocalDate.of(2026, 12, 13)));
    }

    @Test
    void prorrogaFeriadosConfigurados() {
        DiaUtilService service = new DiaUtilService("2026-12-14, 2026-12-15");
        assertEquals(LocalDate.of(2026, 12, 16),
                service.proximoDiaUtil(LocalDate.of(2026, 12, 12)));
    }

    @Test
    void devolveNuloParaDataNula() {
        DiaUtilService service = new DiaUtilService("");
        assertNull(service.proximoDiaUtil(null));
    }
}
