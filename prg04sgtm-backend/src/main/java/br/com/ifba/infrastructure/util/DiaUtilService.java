package br.com.ifba.infrastructure.util;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Serviço de calendário de dias úteis.
 *
 * <p>Os feriados nacionais, estaduais (BA) e móveis são calculados em
 * {@link DiaUtil} para qualquer ano. Aqui são lidas apenas as configurações:</p>
 * <ul>
 *   <li>{@code iptu.feriados} ({@code IPTU_FERIADOS}): datas avulsas
 *       {@code yyyy-MM-dd} separadas por vírgula.</li>
 *   <li>{@code iptu.feriados.municipais} ({@code IPTU_FERIADOS_MUNICIPAIS}):
 *       feriados municipais no formato {@code MM-dd}, aplicados a todos os anos.</li>
 * </ul>
 */
@Service
public class DiaUtilService {

    private static final Logger log = LoggerFactory.getLogger(DiaUtilService.class);

    private static final DateTimeFormatter FORMATO_MUNICIPAL = DateTimeFormatter.ofPattern("MM-dd");

    public DiaUtilService(
            @Value("${iptu.feriados:}") final String feriadosConfigurados,
            @Value("${iptu.feriados.municipais:}") final String feriadosMunicipaisConfigurados) {
        Set<LocalDate> feriadosAvulsos = parseDatas(feriadosConfigurados);
        Set<MonthDay> feriadosMunicipais = parseMunicipais(feriadosMunicipaisConfigurados);

        DiaUtil.configurarFeriados(feriadosAvulsos, feriadosMunicipais);

        if (!feriadosAvulsos.isEmpty()) {
            log.info("Feriados avulsos configurados: {}", feriadosAvulsos);
        }
        if (!feriadosMunicipais.isEmpty()) {
            log.info("Feriados municipais recorrentes configurados (MM-dd): {}", feriadosMunicipais);
        }
        log.info("Feriados nacionais, estaduais (BA) e móveis são calculados automaticamente por ano.");
    }

    public LocalDate proximoDiaUtil(final LocalDate data) {
        return DiaUtil.proximoDiaUtil(data);
    }

    public boolean ehDiaUtil(final LocalDate data) {
        return DiaUtil.ehDiaUtil(data);
    }

    private Set<LocalDate> parseDatas(final String valor) {
        Set<LocalDate> datas = new HashSet<>();
        if (valor == null || valor.isBlank()) {
            return datas;
        }
        for (String parte : valor.split(",")) {
            String texto = parte.trim();
            if (texto.isEmpty()) {
                continue;
            }
            try {
                datas.add(LocalDate.parse(texto));
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException(
                        "Feriado inválido em iptu.feriados: '" + texto
                        + "'. Use o formato yyyy-MM-dd.", exception);
            }
        }
        return datas;
    }

    private Set<MonthDay> parseMunicipais(final String valor) {
        Set<MonthDay> datas = new HashSet<>();
        if (valor == null || valor.isBlank()) {
            return datas;
        }
        for (String parte : valor.split(",")) {
            String texto = parte.trim();
            if (texto.isEmpty()) {
                continue;
            }
            try {
                datas.add(MonthDay.parse(texto, FORMATO_MUNICIPAL));
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException(
                        "Feriado municipal inválido em iptu.feriados.municipais: '" + texto
                        + "'. Use o formato MM-dd (ex.: 06-13,09-18).", exception);
            }
        }
        return datas;
    }
}
