package br.com.ifba.infrastructure.util;

import br.com.ifba.infrastructure.exception.BusinessException;
import java.time.LocalDate;

/**
 * Janela de exercícios aceita pelo sistema: ano atual -5 até ano atual +1
 * (CTN Art. 173, prazo decadencial de cinco anos).
 */
public final class ExercicioFiscal {

    public static final int ANOS_RETROATIVOS = 5;

    public static final int ANOS_FUTUROS = 1;

    private ExercicioFiscal() {
    }

    public static int anoAtual() {
        return LocalDate.now().getYear();
    }

    public static int anoMinimo() {
        return anoAtual() - ANOS_RETROATIVOS;
    }

    public static int anoMaximo() {
        return anoAtual() + ANOS_FUTUROS;
    }

    public static void validarJanela(final Integer ano) {
        if (ano == null || ano < anoMinimo() || ano > anoMaximo()) {
            throw new BusinessException(
                    "O ano de exercício deve estar entre " + anoMinimo()
                    + " e " + anoMaximo() + ".");
        }
    }
}
