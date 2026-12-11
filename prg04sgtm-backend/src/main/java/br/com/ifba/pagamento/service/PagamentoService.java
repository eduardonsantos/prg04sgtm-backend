package br.com.ifba.pagamento.service;

import br.com.ifba.boleto.dto.ValorAtualizadoBoletoDto;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import br.com.ifba.boleto.service.BoletoValorService;
import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.infrastructure.exception.ResourceNotFoundException;
import br.com.ifba.pagamento.entity.Pagamento;
import br.com.ifba.pagamento.repository.PagamentoRepository;
import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.service.UsuarioAutenticadoProvider;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de negócio de Pagamento (baixa e estorno).
 *
 * @author Sistema de Tributos
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PagamentoService implements PagamentoIService {

    private final PagamentoRepository         pagamentoRepository;

    private final BoletosPrefeituraRepository boletoRepository;

    private final BoletoValorService          boletoValorService;

    private final UsuarioAutenticadoProvider  usuarioAutenticadoProvider;

    private static final Logger log = LoggerFactory.getLogger(PagamentoService.class);

    // -------------------------------------------------------------------------
    // SAVE (baixa manual de boleto)
    // -------------------------------------------------------------------------
    @Override
    public Pagamento salvar(Pagamento pagamento) {
        if (pagamento == null || pagamento.getId() != null) {
            throw new BusinessException("Dados inválidos para criação.");
        }
        if (pagamento.getBoletoPrefeitura() == null
                || pagamento.getBoletoPrefeitura().getId() == null) {
            throw new BusinessException("Dados inválidos para criação.");
        }
        if (pagamento.getValorPago() == null || pagamento.getValorPago().signum() <= 0) {
            throw new BusinessException("O valor pago deve ser maior que zero.");
        }

        Long boletoId = pagamento.getBoletoPrefeitura().getId();
        Usuario operador = usuarioAutenticadoProvider.get();
        if (!Boolean.TRUE.equals(operador.getAtivo())) {
            throw new BusinessException("O usuário operador está inativo.");
        }
        log.info("Processando baixa manual. BoletoID: {}, UsuarioID: {}",
                boletoId, operador.getId());

        // Lock pessimista: serializa baixas concorrentes do mesmo boleto.
        BoletosPrefeitura boleto = boletoRepository.findByIdForUpdate(boletoId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Boleto não encontrado no banco de dados."));

        if (!boleto.estaAtivo()) {
            throw new BusinessException("Não é possível pagar um boleto inativo.");
        }
        if (boleto.getLancamentoImposto() == null
                || !Boolean.TRUE.equals(boleto.getLancamentoImposto().getAtivo())) {
            throw new BusinessException("O lançamento do boleto está inativo.");
        }

        // Mesma regra do job de vencimento, aplicada na hora do pagamento.
        boleto.marcarVencido();

        if (!"PENDENTE".equals(boleto.getStatus())
                && !"VENCIDO".equals(boleto.getStatus())) {
            throw new BusinessException(
                    "Somente boletos PENDENTES ou VENCIDOS podem ser pagos. Status atual: "
                    + boleto.getStatus() + ".");
        }

        if (pagamentoRepository.existsByBoletoPrefeituraIdAndAtivoTrue(boletoId)) {
            throw new BusinessException(
                    "Este boleto já possui um pagamento ativo registrado.");
        }

        ValorAtualizadoBoletoDto valorAtualizado = boletoValorService.calcular(boleto);
        if (pagamento.getValorPago().compareTo(valorAtualizado.getValorTotal()) != 0) {
            throw new BusinessException(
                    "Valor pago divergente. Total atualizado do boleto: R$ "
                    + valorAtualizado.getValorTotal() + " (original R$ "
                    + valorAtualizado.getValorOriginal() + ", multa R$ "
                    + valorAtualizado.getMulta() + ", juros R$ "
                    + valorAtualizado.getJuros() + ").");
        }

        pagamento.processarBaixaManual(
                boleto,
                operador,
                pagamento.getValorPago(),
                pagamento.getDataPagamento());

        boletoRepository.save(boleto);

        Pagamento salvo = pagamentoRepository.save(pagamento);
        log.info("Pagamento ID {} registrado com sucesso para o Boleto ID {}.",
                salvo.getId(), boletoId);
        return salvo;
    }

    @Override
    public Pagamento atualizar(Long id, Pagamento dadosNovos) {
        log.info("Iniciando processo de atualização do Pagamento ID: {}", id);
        if (id == null || dadosNovos == null || dadosNovos.getBoletoPrefeitura() == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        Pagamento pagamentoExistente = buscarPorId(id);

        Long boletoId = dadosNovos.getBoletoPrefeitura().getId();
        Long boletoAtualId = pagamentoExistente.getBoletoPrefeitura() == null
                ? null
                : pagamentoExistente.getBoletoPrefeitura().getId();

        if (boletoId != null && !boletoId.equals(boletoAtualId)) {
            throw new BusinessException(
                    "Não é permitido trocar o boleto de um pagamento. "
                    + "Estorne o pagamento atual e registre um novo.");
        }

        // Nada além do vínculo com o boleto era editável; o operador vem do token.
        return pagamentoExistente;
    }

    // -------------------------------------------------------------------------
    // FIND BY ID
    // -------------------------------------------------------------------------
    @Override
    public Pagamento buscarPorId(Long id) {
        log.info("Buscando Pagamento ID: {}", id);
        if (id == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        Pagamento pagamento = pagamentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recurso não encontrado."));
        if (!Boolean.TRUE.equals(pagamento.getAtivo())) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        return pagamento;
    }

    // -------------------------------------------------------------------------
    // FIND ALL (paginado)
    // -------------------------------------------------------------------------
    @Override
    public Page<Pagamento> findAll(Pageable pageable) {
        log.info("Listando todos os Pagamentos ativos.");
        return pagamentoRepository.findByAtivoTrue(pageable);
    }

    // -------------------------------------------------------------------------
    // FIND BY USUARIO
    // -------------------------------------------------------------------------
    @Override
    public List<Pagamento> listarPorUsuario(Long usuarioId) {
        log.info("Listando pagamentos do Usuário ID: {}", usuarioId);
        return pagamentoRepository.findByUsuarioIdAndAtivoTrue(usuarioId);
    }

    // -------------------------------------------------------------------------
    // DELETE — Estorno
    // -------------------------------------------------------------------------
    @Override
    public void estornar(Long id) {
        log.info("Iniciando estorno do Pagamento ID: {}", id);

        if (id == null || id <= 0) {
            log.error("Tentativa de estornar com ID nulo ou inválido.");
            throw new BusinessException("O ID do pagamento é inválido.");
        }

        Pagamento pagamento = buscarPorId(id);

        if (!Boolean.TRUE.equals(pagamento.getAtivo())
                || "ESTORNADO".equals(pagamento.getStatus())) {
            throw new BusinessException(
                    "Este pagamento já foi estornado anteriormente.");
        }
        if (pagamento.getBoletoPrefeitura() == null) {
            throw new BusinessException("Pagamento sem boleto vinculado.");
        }

        BoletosPrefeitura boleto = boletoRepository
                .findByIdForUpdate(pagamento.getBoletoPrefeitura().getId())
                .orElseThrow(() -> new BusinessException(
                        "Boleto do pagamento não encontrado."));

        pagamento.estornar();
        boletoRepository.save(boleto);
        pagamentoRepository.save(pagamento);
        log.info("Pagamento ID {} estornado. Boleto ID {} reaberto como {}.",
                id, boleto.getId(), boleto.getStatus());
    }
}
