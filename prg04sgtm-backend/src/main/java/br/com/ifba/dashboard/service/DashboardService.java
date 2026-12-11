package br.com.ifba.dashboard.service;

import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import br.com.ifba.dashboard.dto.DashboardResumoDto;
import br.com.ifba.lancamento.repository.LancamentoImpostoRepository;
import br.com.ifba.pagamento.repository.PagamentoRepository;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Agrega os totais exibidos no dashboard.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final LancamentoImpostoRepository lancamentoRepository;

    private final PagamentoRepository pagamentoRepository;

    private final BoletosPrefeituraRepository boletoRepository;

    public DashboardResumoDto resumo() {
        Map<String, Long> boletosPorStatus = boletoRepository.contarPorStatus().stream()
                .collect(Collectors.toMap(
                        linha -> String.valueOf(linha[0]),
                        linha -> ((Number) linha[1]).longValue(),
                        (primeiro, segundo) -> primeiro,
                        LinkedHashMap::new));

        return DashboardResumoDto.builder()
                .totalLancado(valor(lancamentoRepository.somarTotalLancado()))
                .totalArrecadado(valor(pagamentoRepository.somarTotalArrecadado()))
                .totalEmAberto(valor(boletoRepository.somarEmAberto()))
                .totalVencido(valor(boletoRepository.somarVencido()))
                .boletosPorStatus(boletosPorStatus)
                .build();
    }

    private BigDecimal valor(final BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO.setScale(2) : valor;
    }
}
