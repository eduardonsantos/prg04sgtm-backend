package br.com.ifba.infrastructure.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Serviço de calendário de dias úteis. Os feriados são configurados em
 * {@code iptu.feriados} como datas {@code yyyy-MM-dd} separadas por vírgula.
 */
@Service
public class DiaUtilService {

    private static final Logger log = LoggerFactory.getLogger(DiaUtilService.class);

    public DiaUtilService(@Value("${iptu.feriados:}") final String feriadosConfigurados) {
        Set<LocalDate> feriados = parse(feriadosConfigurados);
        DiaUtil.configurarFeriados(feriados);
        if (!feriados.isEmpty()) {
            log.info("Feriados configurados para o calendário de vencimentos: {}", feriados);
        }
    }

    public LocalDate proximoDiaUtil(final LocalDate data) {
        return DiaUtil.proximoDiaUtil(data);
    }

    public boolean ehDiaUtil(final LocalDate data) {
        return DiaUtil.ehDiaUtil(data);
    }

    private Set<LocalDate> parse(final String valor) {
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
}
