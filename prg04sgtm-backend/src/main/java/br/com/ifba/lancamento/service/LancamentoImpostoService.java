package br.com.ifba.lancamento.service;

import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.infrastructure.exception.ResourceNotFoundException;

import br.com.ifba.imposto.entity.Imposto;
import br.com.ifba.imposto.entity.ImpostoIPTU;
import br.com.ifba.imposto.repository.ImpostoRepository;
import br.com.ifba.imovel.entity.Imovel;
import br.com.ifba.imovel.repository.ImovelRepository;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import br.com.ifba.boleto.service.CodigoBarrasService;
import br.com.ifba.infrastructure.util.DiaUtilService;
import br.com.ifba.infrastructure.util.ExercicioFiscal;
import br.com.ifba.lancamento.entity.LancamentoImposto;
import br.com.ifba.lancamento.repository.LancamentoImpostoRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação das regras de negócio para LancamentoImposto.
 *
 * @author Sistema de Tributos
 */
@Service
@RequiredArgsConstructor
@Transactional
public class LancamentoImpostoService implements LancamentoImpostoIService {

    private final LancamentoImpostoRepository lancamentoRepository;

    private final ImovelRepository            imovelRepository;

    private final ImpostoRepository           impostoRepository;

    private final CodigoBarrasService         codigoBarrasService;

    private final BoletosPrefeituraRepository boletoRepository;

    private final DiaUtilService              diaUtilService;

    @Value("${iptu.valor-m2-terreno:500.00}")
    private BigDecimal valorM2Terreno;

    @Value("${iptu.valor-m2-construcao:800.00}")
    private BigDecimal valorM2Construcao;

    @Value("${iptu.parcela-minima:30.00}")
    private BigDecimal parcelaMinima;

    @Value("${iptu.cota-unica.desconto-percentual:10.00}")
    private BigDecimal cotaUnicaDescontoPercentual;

    private static final Logger log = LoggerFactory.getLogger(LancamentoImpostoService.class);

    // -------------------------------------------------------------------------
    // SAVE
    // -------------------------------------------------------------------------
    @Override
    public LancamentoImposto salvar(LancamentoImposto lancamento, Integer quantidadeParcelas) {
        return salvar(lancamento, quantidadeParcelas, false);
    }

    @Override
    public LancamentoImposto salvar(LancamentoImposto lancamento, Integer quantidadeParcelas,
            boolean cotaUnica) {
        log.info("Iniciando processo de salvar LancamentoImposto.");
        if (lancamento == null || lancamento.getId() != null
                || lancamento.getImovel() == null || lancamento.getImovel().getId() == null
                || lancamento.getImposto() == null || lancamento.getImposto().getId() == null) {
            throw new BusinessException("Dados inválidos para criação.");
        }

        validarParcelas(quantidadeParcelas);

        Imovel  imovel  = imovelRepository.findByIdForUpdate(lancamento.getImovel().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Imóvel de ID " + lancamento.getImovel().getId()
                        + " não encontrado no banco de dados."));
        Imposto imposto = findImpostoById(lancamento.getImposto().getId());

        if (!Boolean.TRUE.equals(imovel.getAtivo())) {
            throw new BusinessException(
                    "Não é possível lançar imposto sobre um imóvel inativo.");
        }
        if (!Boolean.TRUE.equals(imposto.getAtivo())) {
            throw new BusinessException(
                    "Não é possível lançar um imposto inativo.");
        }

        Integer ano = lancamento.getAno() != null
                ? lancamento.getAno()
                : LocalDate.now().getYear();
        ExercicioFiscal.validarJanela(ano);
        if (imposto.getAnoExercicio() == null || !ano.equals(imposto.getAnoExercicio())) {
            throw new BusinessException(
                    "O ano do lançamento deve coincidir com o ano de exercício do imposto.");
        }

        if (lancamentoRepository.existsByImovelIdAndImpostoIdAndAnoAndAtivoTrue(
                imovel.getId(), imposto.getId(), ano)) {
            throw new BusinessException(
                    "Já existe um lançamento ativo para este imóvel com este imposto no ano "
                    + ano + ".");
        }
        if (lancamentoRepository.countIptuAtivoPorImovelEAno(imovel.getId(), ano) > 0) {
            throw new BusinessException(
                    "Já existe um lançamento ativo de IPTU para este imóvel no ano "
                    + ano + ".");
        }

        lancamento.processarLancamento(
                imovel, imposto, valorM2Terreno, valorM2Construcao, ano);

        if (cotaUnica) {
            aplicarDescontoCotaUnica(lancamento, quantidadeParcelas);
        }
        validarValorTotalEParcelas(lancamento.getValorTotalCalculado(), quantidadeParcelas);

        LancamentoImposto salvo = lancamentoRepository.save(lancamento);
        final Long lancamentoId = salvo.getId();
        final int anoLancamento = salvo.getAno();
        salvo.gerarBoletosPrefeitura(quantidadeParcelas, parcela ->
                codigoBarrasService.gerar(lancamentoId, parcela, anoLancamento,
                        imovel.getId(), imposto.getId()),
                diaUtilService::proximoDiaUtil);
        salvo = lancamentoRepository.save(salvo);
        log.info("LancamentoImposto ID {} salvo. Valor: R$ {}. Parcelas: {}.",
                salvo.getId(), salvo.getValorTotalCalculado(), quantidadeParcelas);
        return salvo;
    }

    // -------------------------------------------------------------------------
    // UPDATE
    // -------------------------------------------------------------------------
    @Override
    public LancamentoImposto atualizar(Long id, LancamentoImposto dadosNovos) {
        log.info("Atualizando LancamentoImposto ID: {}", id);
        if (id == null || dadosNovos == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }

        LancamentoImposto existente = buscarPorId(id);

        if (existente.getBoletos() != null && !existente.getBoletos().isEmpty()) {
            throw new BusinessException(
                    "Este lançamento já possui boletos emitidos. "
                    + "Inative-o e crie um novo lançamento para alterar o imposto.");
        }

        if (dadosNovos.getImposto() != null && dadosNovos.getImposto().getId() != null) {
            Imposto novoImposto = findImpostoById(dadosNovos.getImposto().getId());
            if (!Boolean.TRUE.equals(novoImposto.getAtivo())) {
                throw new BusinessException("Não é possível usar um imposto inativo.");
            }
            if (novoImposto.getAnoExercicio() == null
                    || !novoImposto.getAnoExercicio().equals(existente.getAno())) {
                throw new BusinessException(
                        "O ano de exercício do novo imposto deve coincidir com o ano "
                        + "do lançamento.");
            }

            if (novoImposto instanceof ImpostoIPTU
                    && lancamentoRepository.countOutroIptuAtivoPorImovelEAno(
                            existente.getImovel().getId(), existente.getAno(),
                            existente.getId()) > 0) {
                throw new BusinessException(
                        "Já existe um lançamento ativo de IPTU para este imóvel no ano "
                        + existente.getAno() + ".");
            }

            BigDecimal valorTotal = novoImposto
                    .calcularImposto(existente.getImovel(), valorM2Terreno, valorM2Construcao)
                    .setScale(2, RoundingMode.HALF_EVEN);
            if (valorTotal.signum() <= 0) {
                throw new BusinessException(
                        "O valor total do lançamento deve ser maior que zero.");
            }

            existente.setImposto(novoImposto);
            existente.setValorTotalCalculado(valorTotal);
            existente.setValorVenalCalculado(novoImposto
                    .valorVenalBase(existente.getImovel(), valorM2Terreno, valorM2Construcao)
                    .setScale(2, RoundingMode.HALF_EVEN));
            existente.setAliquotaAplicada(novoImposto.aliquotaAplicada(existente.getImovel()));
            log.info("Imposto atualizado. Novo valor total: R$ {}",
                    existente.getValorTotalCalculado());
        }

        return lancamentoRepository.save(existente);
    }


    @Override
    public LancamentoImposto buscarPorId(Long id) {
        log.info("Buscando LancamentoImposto ID: {}", id);
        if (id == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        LancamentoImposto lancamento = lancamentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recurso não encontrado."));
        if (!Boolean.TRUE.equals(lancamento.getAtivo())) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        return lancamento;
    }


    @Override
    public Page<LancamentoImposto> findAll(Pageable pageable) {
        log.info("Listando todos os LancamentoImpostos ativos.");
        return lancamentoRepository.findByAtivoTrue(pageable);
    }


    @Override
    public List<LancamentoImposto> findByImovel(Long imovelId) {
        log.info("Listando lançamentos do Imóvel ID: {}", imovelId);
        return lancamentoRepository.findByImovelIdAndAtivoTrue(imovelId);
    }


    @Override
    public void inativar(Long id) {
        log.info("Inativando LancamentoImposto ID: {}", id);

        if (id == null || id <= 0) {
            log.error("Tentativa de deletar com ID nulo ou inválido.");
            throw new BusinessException("O ID do lançamento é inválido.");
        }

        LancamentoImposto lancamento = buscarPorId(id);

        // Lock pessimista nas parcelas antes de decidir sobre a inativação.
        List<BoletosPrefeitura> boletos = boletoRepository
                .findByLancamentoImpostoIdAndAtivoTrueForUpdate(id);

        boolean possuiBoletoPago = boletos.stream()
                .anyMatch(boleto -> "PAGO".equals(boleto.getStatus()));
        if (possuiBoletoPago) {
            throw new BusinessException(
                    "Não é possível inativar um lançamento com boleto pago. "
                    + "Estorne o pagamento antes.");
        }

        lancamento.inativar();
        lancamentoRepository.save(lancamento);

        log.info("LancamentoImposto ID {} inativado com sucesso.", id);
    }


    private Imovel findImovelById(Long id) {
        return imovelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Imóvel de ID " + id + " não encontrado no banco de dados."));
    }

    private Imposto findImpostoById(Long id) {
        return impostoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Imposto de ID " + id + " não encontrado no banco de dados."));
    }

    private void validarParcelas(Integer parcelas) {
        if (parcelas == null || parcelas < 1 || parcelas > 12) {
            throw new BusinessException(
                    "O número de parcelas deve ser entre 1 e 12.");
        }
    }

    private void aplicarDescontoCotaUnica(LancamentoImposto lancamento,
            Integer quantidadeParcelas) {
        if (quantidadeParcelas == null || quantidadeParcelas != 1) {
            throw new BusinessException(
                    "O pagamento em cota única exige exatamente 1 parcela.");
        }
        BigDecimal total = lancamento.getValorTotalCalculado();
        if (total == null) {
            return;
        }
        BigDecimal desconto = total.multiply(cotaUnicaDescontoPercentual)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_EVEN);
        lancamento.setValorTotalCalculado(
                total.subtract(desconto).setScale(2, RoundingMode.HALF_EVEN));
    }

    private void validarValorTotalEParcelas(BigDecimal valorTotal,
            Integer quantidadeParcelas) {
        if (valorTotal == null || valorTotal.signum() <= 0) {
            throw new BusinessException(
                    "O valor total do lançamento deve ser maior que zero.");
        }
        if (quantidadeParcelas != null && quantidadeParcelas > 1) {
            BigDecimal valorBase = valorTotal.divide(
                    BigDecimal.valueOf(quantidadeParcelas), 2, RoundingMode.DOWN);
            if (valorBase.compareTo(parcelaMinima) < 0) {
                throw new BusinessException(
                        "O valor de cada parcela (R$ " + valorBase
                        + ") não pode ser inferior ao mínimo de R$ "
                        + parcelaMinima + ".");
            }
        }
    }
}
