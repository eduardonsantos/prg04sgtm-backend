package br.com.ifba.pagamento.service;

import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import br.com.ifba.pagamento.entity.Pagamento;
import br.com.ifba.pagamento.repository.PagamentoRepository;
import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.repository.UsuarioRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação das regras de negócio para Pagamento.
 *
 * @author Sistema de Tributos
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PagamentoService implements PagamentoIService {

    private final PagamentoRepository         pagamentoRepository;

    private final BoletosPrefeituraRepository boletoRepository;

    private final UsuarioRepository           usuarioRepository;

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
                || pagamento.getBoletoPrefeitura().getId() == null
                || pagamento.getUsuario() == null
                || pagamento.getUsuario().getId() == null) {
            throw new BusinessException("Dados inválidos para criação.");
        }
        Long boletoId = pagamento.getBoletoPrefeitura().getId();
        Long usuarioId = pagamento.getUsuario().getId();
        log.info("Processando baixa manual. BoletoID: {}, UsuarioID: {}", boletoId, usuarioId);

        BoletosPrefeitura boleto = boletoRepository.findById(boletoId)
                .orElseThrow(() -> new BusinessException(
                        "Boleto não encontrado no banco de dados."));

        if (pagamentoRepository.existsByBoletoPrefeituraIdAndAtivoTrue(boletoId)) {
            throw new BusinessException(
                    "Este boleto já possui um pagamento ativo registrado.");
        }

        if ("PAGO".equals(boleto.getStatus())) {
            throw new BusinessException(
                    "Este boleto já está marcado como PAGO.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BusinessException(
                        "Usuário operador não encontrado no banco de dados."));

        pagamento.processarBaixaManual(boleto, usuario);

        boletoRepository.save(boleto);

        Pagamento salvo = pagamentoRepository.save(pagamento);
        log.info("Pagamento ID {} registrado com sucesso para o Boleto ID {}.",
                salvo.getId(), boletoId);
        return salvo;
    }

    @Override
    public Pagamento atualizar(Long id, Pagamento dadosNovos) {
        log.info("Iniciando processo de atualização do Pagamento ID: {}", id);
        if (id == null || dadosNovos == null) {
            throw new BusinessException("Recurso não encontrado.");
        }
        Pagamento pagamentoExistente = buscarPorId(id);

        Long boletoId = dadosNovos.getBoletoPrefeitura().getId();
        BoletosPrefeitura boletoNovo = boletoRepository.findById(boletoId)
                .orElseThrow(() -> new BusinessException(
                        "Boleto não encontrado no banco de dados."));
        Long usuarioId = dadosNovos.getUsuario().getId();
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BusinessException(
                        "Usuário operador não encontrado no banco de dados."));

        if (Boolean.FALSE.equals(pagamentoExistente.getAtivo())) {
            throw new BusinessException("Pagamento não encontrado no banco de dados.");
        }

        BoletosPrefeitura boletoAntigo = pagamentoExistente.getBoletoPrefeitura();
        Long boletoAntigoId = boletoAntigo == null ? null : boletoAntigo.getId();

        if (boletoId.equals(boletoAntigoId)) {
            if (!usuarioId.equals(pagamentoExistente.getUsuario().getId())) {
                pagamentoExistente.setUsuario(usuario);
                return pagamentoRepository.save(pagamentoExistente);
            }
            return pagamentoExistente;
        }

        if (pagamentoRepository.existsByBoletoPrefeituraIdAndAtivoTrue(boletoId)) {
            throw new BusinessException(
                    "Este boleto já possui um pagamento ativo registrado.");
        }
        if ("PAGO".equals(boletoNovo.getStatus())) {
            throw new BusinessException(
                    "Este boleto já está marcado como PAGO.");
        }

        if (boletoAntigo != null) {
            boletoAntigo.estornar();
            boletoRepository.save(boletoAntigo);
        }

        pagamentoExistente.processarBaixaManual(boletoNovo, usuario);
        boletoRepository.save(boletoNovo);
        return pagamentoRepository.save(pagamentoExistente);
    }

    // -------------------------------------------------------------------------
    // FIND BY ID
    // -------------------------------------------------------------------------
    @Override
    public Pagamento buscarPorId(Long id) {
        log.info("Buscando Pagamento ID: {}", id);
        if (id == null) {
            throw new BusinessException("Recurso não encontrado.");
        }
        Pagamento pagamento = pagamentoRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Recurso não encontrado."));
        if (Boolean.FALSE.equals(pagamento.getAtivo())) {
            throw new BusinessException("Recurso não encontrado.");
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

        if ("ESTORNADO".equals(pagamento.getStatus())) {
            throw new BusinessException(
                    "Este pagamento já foi estornado anteriormente.");
        }

        pagamento.estornar();
        boletoRepository.save(pagamento.getBoletoPrefeitura());
        pagamentoRepository.save(pagamento);
        log.info("Pagamento ID {} estornado. Boleto ID {} revertido para PENDENTE.",
                id, pagamento.getBoletoPrefeitura() != null ? pagamento.getBoletoPrefeitura().getId() : null);
    }
}
