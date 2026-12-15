package br.com.ifba.infrastructure.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Regras de calendário para vencimentos: sábados, domingos e feriados são
 * prorrogados para o próximo dia útil.
 *
 * <p>Os feriados nacionais fixos, o feriado estadual da Bahia e os feriados
 * móveis (Carnaval, Sexta-feira Santa e Corpus Christi) são calculados em tempo
 * de execução para qualquer ano, sem lista manual. Feriados municipais são
 * informados como {@code MM-dd} (aplicados a todos os anos) e datas avulsas como
 * {@code yyyy-MM-dd}, ambos configurados pelo {@link DiaUtilService}.</p>
 *
 * <p>A classe é estática para que as entidades de domínio possam aplicar a mesma
 * regra sem depender de injeção do Spring.</p>
 */
public final class DiaUtil {

    /** Feriados nacionais fixos e o feriado estadual da Bahia (02/07). */
    private static final Set<MonthDay> FERIADOS_FIXOS = Set.of(
            MonthDay.of(1, 1),
            MonthDay.of(4, 21),
            MonthDay.of(5, 1),
            MonthDay.of(7, 2),
            MonthDay.of(9, 7),
            MonthDay.of(10, 12),
            MonthDay.of(11, 2),
            MonthDay.of(11, 15),
            MonthDay.of(11, 20),
            MonthDay.of(12, 25));

    private static volatile Set<LocalDate> feriadosAvulsos = Set.of();

    private static volatile Set<MonthDay> feriadosMunicipais = Set.of();

    private DiaUtil() {
    }

    /**
     * Configura apenas as datas avulsas ({@code yyyy-MM-dd}), mantendo os
     * feriados municipais já configurados.
     */
    public static void configurarFeriados(final Set<LocalDate> datas) {
        configurarFeriados(datas, Set.of());
    }

    /**
     * Configura datas avulsas ({@code yyyy-MM-dd}) e feriados municipais
     * recorrentes ({@code MM-dd}, válidos em todos os anos).
     */
    public static void configurarFeriados(final Set<LocalDate> datas,
            final Set<MonthDay> municipais) {
        feriadosAvulsos = datas == null
                ? Set.of()
                : Collections.unmodifiableSet(new HashSet<>(datas));
        feriadosMunicipais = municipais == null
                ? Set.of()
                : Collections.unmodifiableSet(new HashSet<>(municipais));
    }

    /** Datas avulsas configuradas explicitamente. */
    public static Set<LocalDate> getFeriados() {
        return feriadosAvulsos;
    }

    public static LocalDate proximoDiaUtil(final LocalDate data) {
        if (data == null) {
            return null;
        }
        LocalDate resultado = data;
        while (!ehDiaUtil(resultado)) {
            resultado = resultado.plusDays(1);
        }
        return resultado;
    }

    public static boolean ehDiaUtil(final LocalDate data) {
        return data != null && !ehFimDeSemana(data) && !ehFeriado(data);
    }

    public static boolean ehFeriado(final LocalDate data) {
        if (data == null) {
            return false;
        }
        MonthDay diaMes = MonthDay.from(data);
        return FERIADOS_FIXOS.contains(diaMes)
                || feriadosMunicipais.contains(diaMes)
                || feriadosAvulsos.contains(data)
                || feriadosMoveis(data.getYear()).contains(data);
    }

    /**
     * Feriados móveis do ano: Segunda e Terça de Carnaval (-48 e -47 dias em
     * relação à Páscoa), Sexta-feira Santa (-2) e Corpus Christi (+60).
     */
    public static Set<LocalDate> feriadosMoveis(final int ano) {
        final LocalDate pascoa = pascoa(ano);
        return Set.of(
                pascoa.minusDays(48),
                pascoa.minusDays(47),
                pascoa.minusDays(2),
                pascoa.plusDays(60));
    }

    /**
     * Domingo de Páscoa pelo algoritmo de Meeus/Jones/Butcher (calendário
     * gregoriano), válido para qualquer ano.
     */
    public static LocalDate pascoa(final int ano) {
        final int a = ano % 19;
        final int b = ano / 100;
        final int c = ano % 100;
        final int d = b / 4;
        final int e = b % 4;
        final int f = (b + 8) / 25;
        final int g = (b - f + 1) / 3;
        final int h = (19 * a + b - d - g + 15) % 30;
        final int i = c / 4;
        final int k = c % 4;
        final int l = (32 + 2 * e + 2 * i - h - k) % 7;
        final int m = (a + 11 * h + 22 * l) / 451;
        final int mes = (h + l - 7 * m + 114) / 31;
        final int dia = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(ano, mes, dia);
    }

    private static boolean ehFimDeSemana(final LocalDate data) {
        DayOfWeek diaDaSemana = data.getDayOfWeek();
        return diaDaSemana == DayOfWeek.SATURDAY || diaDaSemana == DayOfWeek.SUNDAY;
    }
}
