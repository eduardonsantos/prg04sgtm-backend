package br.com.ifba.boleto.service;

import br.com.ifba.boleto.dto.ValorAtualizadoBoletoDto;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.infrastructure.exception.ResourceNotFoundException;
import br.com.ifba.infrastructure.util.DiaUtilService;
import br.com.ifba.lancamento.entity.LancamentoImposto;
import br.com.ifba.lancamento.repository.LancamentoImpostoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de negócio de BoletosPrefeitura.
 *
 * @author eduardo
 */
@Service
@RequiredArgsConstructor
@Transactional
public class BoletosPrefeituraService implements BoletosPrefeituraIService {

    private final BoletosPrefeituraRepository boletoRepository;

    private final LancamentoImpostoRepository lancamentoRepository;

    private final CodigoBarrasService codigoBarrasService;

    private final BoletoValorService boletoValorService;

    private final DiaUtilService diaUtilService;

    private static final Logger log = LoggerFactory.getLogger(BoletosPrefeituraService.class);

    @Override
    public BoletosPrefeitura salvar(BoletosPrefeitura boleto) {
        log.info("Iniciando o processo de salvar BoletosPrefeitura.");
        if (boleto == null || boleto.getId() != null) {
            throw new BusinessException("Dados inválidos para criação.");
        }
        if (boleto.getLancamentoImposto() == null
                || boleto.getLancamentoImposto().getId() == null) {
            throw new BusinessException("O lançamento do boleto é obrigatório.");
        }
        LancamentoImposto lancamento = lancamentoRepository
                .findById(boleto.getLancamentoImposto().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Lançamento de imposto não encontrado no banco de dados."));
        if (!Boolean.TRUE.equals(lancamento.getAtivo())) {
            throw new BusinessException("Não é possível emitir boleto de lançamento inativo.");
        }
        boleto.setLancamentoImposto(lancamento);

        if (boleto.getValorBoleto() == null
                || boleto.getValorBoleto().signum() <= 0) {
            throw new BusinessException("O valor do boleto deve ser maior que zero.");
        }
        if (boleto.getDataVencimento() == null) {
            throw new BusinessException("A data de vencimento é obrigatória.");
        }

        if (boleto.getStatus() == null || boleto.getStatus().isBlank()) {
            boleto.setStatus("PENDENTE");
        }
        if ("PAGO".equals(boleto.getStatus())) {
            throw new BusinessException(
                    "Não é permitido criar boleto já PAGO. Use o fluxo de pagamento.");
        }
        validarStatus(boleto.getStatus());

        if (boleto.getAtivo() == null) {
            boleto.setAtivo(true);
        }

        if (boleto.getNumeroParcela() == null) {
            boleto.setNumeroParcela(boletoRepository
                    .findByLancamentoImpostoIdAndAtivoTrue(lancamento.getId()).size() + 1);
        }

        if (boleto.getNumeroCodigoBarras() == null
                || boleto.getNumeroCodigoBarras().isBlank()) {
            int parcela = boleto.getNumeroParcela();
            int ano = lancamento.getAno() != null ? lancamento.getAno() : LocalDate.now().getYear();
            boleto.setNumeroCodigoBarras(codigoBarrasService.gerar(
                    lancamento.getId(),
                    parcela,
                    ano,
                    lancamento.getImovel() != null ? lancamento.getImovel().getId() : null,
                    lancamento.getImposto() != null ? lancamento.getImposto().getId() : null));
        } else {
            validarCodigoBarras(boleto.getNumeroCodigoBarras());
            if (boletoRepository.existsByNumeroCodigoBarras(boleto.getNumeroCodigoBarras())) {
                throw new BusinessException("Este código de barras já está cadastrado.");
            }
        }

        validarIntegridadeContabil(lancamento, null, boleto.getValorBoleto());

        return boletoRepository.save(boleto);
    }

    @Override
    public BoletosPrefeitura atualizar(Long id, BoletosPrefeitura dadosNovos) {
        log.info("Iniciando processo de atualização do Boleto ID: {}", id);
        if (id == null || dadosNovos == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        BoletosPrefeitura boletoExistente = buscarPorId(id);
        BigDecimal valorAnterior = boletoExistente.getValorBoleto();

        if (boletoExistente.estaPago()) {
            throw new BusinessException(
                    "Boleto já pago não pode ser editado. Utilize o estorno de pagamento.");
        }

        if (dadosNovos.getValorBoleto() != null) {
            if (dadosNovos.getValorBoleto().signum() <= 0) {
                throw new BusinessException("O valor do boleto deve ser maior que zero.");
            }
            boletoExistente.setValorBoleto(dadosNovos.getValorBoleto());
        }
        if (dadosNovos.getDataVencimento() != null) {
            boletoExistente.setDataVencimento(dadosNovos.getDataVencimento());
        }
        if (dadosNovos.getStatus() != null && !dadosNovos.getStatus().isBlank()) {
            validarStatus(dadosNovos.getStatus());
            if ("PAGO".equals(dadosNovos.getStatus())) {
                throw new BusinessException(
                        "O status PAGO só pode ser definido pelo fluxo de pagamento.");
            }
            boletoExistente.setStatus(dadosNovos.getStatus());
        }
        if (valorDiferente(valorAnterior, boletoExistente.getValorBoleto())) {
            validarIntegridadeContabil(boletoExistente.getLancamentoImposto(),
                    boletoExistente.getId(), boletoExistente.getValorBoleto());
        }
        return boletoRepository.save(boletoExistente);
    }

    @Override
    public BoletosPrefeitura buscarPorId(Long id) {
        log.info("Buscando BoletosPrefeitura ID: {}", id);
        if (id == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        BoletosPrefeitura boleto = boletoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recurso não encontrado."));
        if (!Boolean.TRUE.equals(boleto.getAtivo())) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        return boleto;
    }

    @Override
    public Page<BoletosPrefeitura> findAll(Pageable pageable) {
        log.info("Listando todos os Boletos ativos.");
        return boletoRepository.findByAtivoTrue(pageable);
    }

    @Override
    public List<BoletosPrefeitura> listarPorLancamento(Long lancamentoId) {
        log.info("Listando boletos do LancamentoImposto ID: {}", lancamentoId);
        return boletoRepository.findByLancamentoImpostoIdAndAtivoTrue(lancamentoId);
    }

    @Override
    public List<BoletosPrefeitura> listarPendentes() {
        log.info("Listando boletos com status PENDENTE e ainda dentro do prazo útil.");
        return boletoRepository.findByStatusAndAtivoTrue("PENDENTE").stream()
                .filter(boleto -> !boleto.verificarVencimento())
                .toList();
    }

    @Override
    public ValorAtualizadoBoletoDto valorAtualizado(Long id) {
        return boletoValorService.calcular(buscarPorId(id), LocalDate.now());
    }

    @Override
    public BoletosPrefeitura atualizarStatus(Long id, String novoStatus) {
        log.info("Atualizando status do Boleto ID {} para '{}'.", id, novoStatus);

        validarStatus(novoStatus);

        BoletosPrefeitura boleto = buscarPorId(id);

        if (boleto.estaPago()) {
            throw new BusinessException(
                    "Boleto já pago. Para revertê-lo utilize o estorno de pagamento.");
        }
        if ("PAGO".equals(novoStatus)) {
            throw new BusinessException(
                    "O status PAGO só pode ser definido pelo fluxo de pagamento.");
        }
        if ("PENDENTE".equals(novoStatus) && boleto.getDataVencimento() != null
                && LocalDate.now().isAfter(
                        diaUtilService.proximoDiaUtil(boleto.getDataVencimento()))) {
            throw new BusinessException(
                    "Não é possível reabrir como PENDENTE um boleto com vencimento "
                    + "já ultrapassado. Mantenha o status VENCIDO.");
        }

        boleto.setStatus(novoStatus);
        return boletoRepository.save(boleto);
    }

    @Override
    public void inativar(Long id) {
        log.info("Inativando BoletosPrefeitura ID: {}", id);

        if (id == null || id <= 0) {
            log.error("Tentativa de deletar com ID nulo ou inválido.");
            throw new BusinessException("O ID do boleto é inválido.");
        }

        BoletosPrefeitura boleto = buscarPorId(id);

        if (boleto.estaPago()) {
            throw new BusinessException(
                    "Não é possível excluir um boleto já pago. "
                    + "Utilize o estorno de pagamento.");
        }

        validarIntegridadeContabil(boleto.getLancamentoImposto(), boleto.getId(), null);

        boleto.inativar();
        boletoRepository.save(boleto);
        log.info("BoletosPrefeitura ID {} inativado com sucesso.", id);
    }

    /**
     * Garante que a operação não rompe a igualdade entre a soma dos boletos
     * ativos do lançamento e o valor total calculado.
     */
    private void validarIntegridadeContabil(LancamentoImposto lancamento,
            Long boletoIdIgnorado, BigDecimal valorSubstituto) {
        if (lancamento == null || lancamento.getValorTotalCalculado() == null) {
            return;
        }
        BigDecimal soma = boletoRepository
                .findByLancamentoImpostoIdAndAtivoTrue(lancamento.getId())
                .stream()
                .filter(boleto -> boletoIdIgnorado == null
                        || !boletoIdIgnorado.equals(boleto.getId()))
                .map(BoletosPrefeitura::getValorBoleto)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (valorSubstituto != null) {
            soma = soma.add(valorSubstituto);
        }
        if (soma.compareTo(lancamento.getValorTotalCalculado()) != 0) {
            throw new BusinessException(
                    "A operação romperia a soma dos boletos ativos em relação "
                    + "ao valor total do lançamento.");
        }
    }

    private boolean valorDiferente(BigDecimal atual, BigDecimal novo) {
        if (atual == null || novo == null) {
            return atual != novo;
        }
        return atual.compareTo(novo) != 0;
    }

    private void validarStatus(String status) {
        if (!"PENDENTE".equals(status)
                && !"PAGO".equals(status)
                && !"VENCIDO".equals(status)) {
            throw new BusinessException(
                    "Status inválido. Valores aceitos: PENDENTE, PAGO, VENCIDO.");
        }
    }

    private void validarCodigoBarras(String codigoBarras) {
        if (!codigoBarras.matches("\\d{44}")) {
            throw new BusinessException(
                    "O código de barras deve conter exatamente 44 dígitos numéricos.");
        }
    }
}
