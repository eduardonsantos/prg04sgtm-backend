package br.com.ifba.boleto.service;

import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import br.com.ifba.infrastructure.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Gera o código de barras simulado (44 dígitos numéricos) de forma determinística.
 *
 * <p>Layout próprio, fora do padrão FEBRABAN: órgão (3) + lançamento (12) +
 * parcela (2) + ano (4) + imóvel (10) + imposto (4) + sequência (8) + DV (1).
 * Em caso de colisão a sequência é incrementada e o código é recalculado.</p>
 */
@Service
@RequiredArgsConstructor
public class CodigoBarrasService {

    private static final int MAX_TENTATIVAS = 10_000;

    private final BoletosPrefeituraRepository boletoRepository;

    public String gerar(final Long lancamentoId, final int parcela, final int ano,
            final Long imovelId, final Long impostoId) {

        for (long sequencia = 0; sequencia < MAX_TENTATIVAS; sequencia++) {
            String base = montarBase(lancamentoId, parcela, ano, imovelId, impostoId, sequencia);
            String codigo = base + calcularDigitoVerificador(base);
            if (!boletoRepository.existsByNumeroCodigoBarras(codigo)) {
                return codigo;
            }
        }
        throw new BusinessException("Não foi possível gerar um código de barras único.");
    }

    private String montarBase(final Long lancamentoId, final int parcela, final int ano,
            final Long imovelId, final Long impostoId, final long sequencia) {
        return String.format("%03d%012d%02d%04d%010d%04d%08d",
                1,
                lancamentoId == null ? 0 : lancamentoId,
                parcela,
                ano,
                imovelId == null ? 0 : imovelId,
                impostoId == null ? 0 : impostoId,
                sequencia);
    }

    /**
     * Dígito verificador módulo 11 com pesos 2..9 da direita para a esquerda.
     */
    String calcularDigitoVerificador(final String base) {
        int soma = 0;
        int peso = 2;
        for (int i = base.length() - 1; i >= 0; i--) {
            soma += Character.digit(base.charAt(i), 10) * peso;
            peso = peso == 9 ? 2 : peso + 1;
        }
        int resto = soma % 11;
        int digito = 11 - resto;
        return String.valueOf(digito >= 10 ? 0 : digito);
    }
}
