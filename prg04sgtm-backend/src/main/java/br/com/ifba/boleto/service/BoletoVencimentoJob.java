package br.com.ifba.boleto.service;

import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import java.time.LocalDate;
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
        int total = boletoRepository.marcarVencidos(LocalDate.now());
        if (total > 0) {
            log.info("Job de vencimento marcou {} boleto(s) como VENCIDO.", total);
        }
    }
}
