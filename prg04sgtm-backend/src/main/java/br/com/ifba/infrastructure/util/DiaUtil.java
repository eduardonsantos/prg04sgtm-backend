package br.com.ifba.infrastructure.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Regras de calendário para vencimentos: sábados, domingos e feriados são
 * prorrogados para o próximo dia útil.
 *
 * <p>Os feriados são configurados pelo {@link DiaUtilService} a partir da
 * propriedade {@code iptu.feriados}. A classe é estática para que as entidades
 * de domínio possam aplicar a mesma regra sem depender de injeção do Spring.</p>
 */
public final class DiaUtil {

    private static volatile Set<LocalDate> feriados = Set.of();

    private DiaUtil() {
    }

    public static void configurarFeriados(final Set<LocalDate> datas) {
        feriados = datas == null
                ? Set.of()
                : Collections.unmodifiableSet(new HashSet<>(datas));
    }

    public static Set<LocalDate> getFeriados() {
        return feriados;
    }

    public static LocalDate proximoDiaUtil(final LocalDate data) {
        if (data == null) {
            return null;
        }
        LocalDate resultado = data;
        while (ehFimDeSemana(resultado) || feriados.contains(resultado)) {
            resultado = resultado.plusDays(1);
        }
        return resultado;
    }

    public static boolean ehDiaUtil(final LocalDate data) {
        return data != null && !ehFimDeSemana(data) && !feriados.contains(data);
    }

    private static boolean ehFimDeSemana(final LocalDate data) {
        DayOfWeek diaDaSemana = data.getDayOfWeek();
        return diaDaSemana == DayOfWeek.SATURDAY || diaDaSemana == DayOfWeek.SUNDAY;
    }
}
