package br.com.ifba.boleto.service;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Job diário que marca boletos PENDENTES vencidos como VENCIDO.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class BoletoVencimentoJob {

    private final BoletosPrefeituraRepository boletoRepository;

    @Scheduled(cron = "${boleto.vencimento.cron:0 5 0 * * *}")
    @Transactional
    public void marcarVencidos() {
        List<BoletosPrefeitura> pendentes =
                boletoRepository.findByStatusAndAtivoTrue("PENDENTE");
        int total = 0;
        for (BoletosPrefeitura boleto : pendentes) {
            // Regra de dia útil: só vence após a data limite efetiva.
            if (boleto.verificarVencimento()) {
                boleto.marcarVencido();
                // Save explícito para disparar auditing (atualizadoEm/Por) e @Version.
                boletoRepository.save(boleto);
                total++;
            }
        }
        if (total > 0) {
            log.info("Job de vencimento marcou {} boleto(s) como VENCIDO.", total);
        }
    }
}
