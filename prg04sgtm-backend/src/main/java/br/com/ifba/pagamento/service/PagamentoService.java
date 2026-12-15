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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    private static final List<String> MEIOS_PAGAMENTO = List.of(
            "PIX", "BOLETO", "DINHEIRO", "CARTAO", "TRANSFERENCIA", "BALCAO");

    private static final String MOTIVO_ESTORNO_PADRAO = "Estorno administrativo";

    /** Fuso oficial do município: a data do pagamento é sempre a de hoje na Bahia. */
    private static final ZoneId FUSO_BAHIA = ZoneId.of("America/Bahia");

    private static final String MENSAGEM_DATA_PAGAMENTO =
            "A data do pagamento deve ser a data de hoje";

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

        LocalDate hoje = LocalDate.now(FUSO_BAHIA);
        if (pagamento.getDataPagamento() != null
                && !hoje.equals(pagamento.getDataPagamento())) {
            throw new BusinessException(MENSAGEM_DATA_PAGAMENTO);
        }
        normalizarMeioPagamento(pagamento);

        Long boletoId = pagamento.getBoletoPrefeitura().getId();
        Usuario operador = usuarioAutenticadoProvider.get();
        if (!Boolean.TRUE.equals(operador.getAtivo())) {
            throw new BusinessException("O usuário operador está inativo.");
        }
        log.info("Processando baixa manual. BoletoID: {}, UsuarioID: {}",
                boletoId, operador.getId());

        BoletosPrefeitura referencia = boletoRepository.findById(boletoId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Boleto não encontrado no banco de dados."));
        if (referencia.getLancamentoImposto() == null) {
            throw new BusinessException("Boleto sem lançamento vinculado.");
        }

        // Lock pessimista em todas as parcelas do lançamento, em ordem fixa de id,
        // serializando baixas/estornos concorrentes do mesmo lançamento.
        List<BoletosPrefeitura> parcelas = boletoRepository
                .findByLancamentoImpostoIdAndAtivoTrueForUpdate(
                        referencia.getLancamentoImposto().getId());
        BoletosPrefeitura boleto = parcelas.stream()
                .filter(parcela -> boletoId.equals(parcela.getId()))
                .findFirst()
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

        validarOrdemPagamento(parcelas, boleto);

        if (pagamentoRepository.existsByBoletoPrefeituraIdAndAtivoTrue(boletoId)) {
            throw new BusinessException(
                    "Este boleto já possui um pagamento ativo registrado.");
        }

        LocalDate dataPagamento = pagamento.getDataPagamento() != null
                ? pagamento.getDataPagamento()
                : hoje;

        ValorAtualizadoBoletoDto valorAtualizado =
                boletoValorService.calcular(boleto, dataPagamento);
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
                dataPagamento);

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
        Pagamento pagamentoExistente = buscarAtivoPorId(id);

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
    /**
     * Busca um pagamento por ID, incluindo os já estornados, para que o histórico
     * de estorno continue legível pela API.
     */
    @Override
    public Pagamento buscarPorId(Long id) {
        log.info("Buscando Pagamento ID: {}", id);
        if (id == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        return pagamentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recurso não encontrado."));
    }

    /**
     * Busca apenas pagamentos vigentes (não estornados). Usado pelas operações de
     * escrita, que devem recusar um pagamento já estornado com 400.
     */
    private Pagamento buscarAtivoPorId(Long id) {
        Pagamento pagamento = buscarPorId(id);
        if (!Boolean.TRUE.equals(pagamento.getAtivo())
                || "ESTORNADO".equals(pagamento.getStatus())) {
            throw new BusinessException("Pagamento já estornado");
        }
        return pagamento;
    }

    // -------------------------------------------------------------------------
    // FIND ALL (paginado)
    // -------------------------------------------------------------------------
    @Override
    public Page<Pagamento> findAll(Pageable pageable, boolean incluirEstornados) {
        if (incluirEstornados) {
            log.info("Listando Pagamentos ativos e estornados.");
            return pagamentoRepository.findByAtivoTrueOrStatus("ESTORNADO", pageable);
        }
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
        estornar(id, null);
    }

    @Override
    public void estornar(Long id, String motivo) {
        log.info("Iniciando estorno do Pagamento ID: {}", id);

        if (id == null || id <= 0) {
            log.error("Tentativa de estornar com ID nulo ou inválido.");
            throw new BusinessException("O ID do pagamento é inválido.");
        }

        Pagamento pagamento = buscarAtivoPorId(id);

        if (pagamento.getBoletoPrefeitura() == null) {
            throw new BusinessException("Pagamento sem boleto vinculado.");
        }

        BoletosPrefeitura boletoReferencia = pagamento.getBoletoPrefeitura();
        BoletosPrefeitura boleto;
        if (boletoReferencia.getLancamentoImposto() != null) {
            List<BoletosPrefeitura> parcelas = boletoRepository
                    .findByLancamentoImpostoIdAndAtivoTrueForUpdate(
                            boletoReferencia.getLancamentoImposto().getId());
            boleto = parcelas.stream()
                    .filter(parcela -> boletoReferencia.getId().equals(parcela.getId()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(
                            "Boleto do pagamento não encontrado."));
            validarOrdemEstorno(parcelas, boleto);
        } else {
            boleto = boletoRepository.findByIdForUpdate(boletoReferencia.getId())
                    .orElseThrow(() -> new BusinessException(
                            "Boleto do pagamento não encontrado."));
        }

        String motivoNormalizado = normalizarMotivoEstorno(motivo);
        String estornadoPor = usuarioAutenticadoProvider.get().getLogin();

        pagamento.setBoletoPrefeitura(boleto);
        pagamento.estornar(motivoNormalizado, estornadoPor, LocalDateTime.now());
        boletoRepository.save(boleto);
        pagamentoRepository.save(pagamento);
        log.info("Pagamento ID {} estornado por {}. Motivo: '{}'. Boleto ID {} reaberto como {}.",
                id, estornadoPor, motivoNormalizado, boleto.getId(), boleto.getStatus());
    }

    private void normalizarMeioPagamento(final Pagamento pagamento) {
        String meio = pagamento.getMeioPagamento();
        if (meio == null || meio.isBlank()) {
            pagamento.setMeioPagamento("BALCAO");
        } else {
            String normalizado = meio.trim().toUpperCase();
            if (!MEIOS_PAGAMENTO.contains(normalizado)) {
                throw new BusinessException(
                        "Meio de pagamento inválido. Valores aceitos: "
                        + String.join(", ", MEIOS_PAGAMENTO) + ".");
            }
            pagamento.setMeioPagamento(normalizado);
        }

        String codigo = pagamento.getCodigoAutenticacao();
        if (codigo != null) {
            String normalizado = codigo.trim();
            if (normalizado.length() > 100) {
                throw new BusinessException(
                        "O código de autenticação deve ter no máximo 100 caracteres.");
            }
            pagamento.setCodigoAutenticacao(normalizado.isEmpty() ? null : normalizado);
        }
    }

    private String normalizarMotivoEstorno(final String motivo) {
        if (motivo == null || motivo.isBlank()) {
            return MOTIVO_ESTORNO_PADRAO;
        }
        String normalizado = motivo.trim();
        if (normalizado.length() < 5) {
            throw new BusinessException(
                    "O motivo do estorno deve ter pelo menos 5 caracteres.");
        }
        return normalizado;
    }

    /**
     * Bloqueia a baixa se houver parcela anterior ainda em aberto.
     */
    private void validarOrdemPagamento(final List<BoletosPrefeitura> parcelas,
            final BoletosPrefeitura boletoAtual) {
        Map<Long, Integer> numeros = numerarParcelas(parcelas);
        int parcelaAtual = numeros.get(boletoAtual.getId());
        for (BoletosPrefeitura parcela : parcelas) {
            int numero = numeros.get(parcela.getId());
            if (numero < parcelaAtual
                    && ("PENDENTE".equals(parcela.getStatus())
                            || "VENCIDO".equals(parcela.getStatus()))) {
                throw new BusinessException(
                        "Existe parcela anterior em aberto (nº " + numero
                        + "). Quite as parcelas na ordem.");
            }
        }
    }

    /**
     * Bloqueia o estorno se houver parcela posterior ainda paga.
     */
    private void validarOrdemEstorno(final List<BoletosPrefeitura> parcelas,
            final BoletosPrefeitura boletoAtual) {
        Map<Long, Integer> numeros = numerarParcelas(parcelas);
        int parcelaAtual = numeros.get(boletoAtual.getId());
        for (BoletosPrefeitura parcela : parcelas) {
            int numero = numeros.get(parcela.getId());
            if (numero > parcelaAtual && "PAGO".equals(parcela.getStatus())) {
                throw new BusinessException(
                        "Existe parcela posterior paga (nº " + numero
                        + "). Estorne da última parcela paga para a primeira.");
            }
        }
    }

    /**
     * Numera as parcelas: usa numeroParcela quando existir e, para registros
     * legados (nulo), infere a posição ordenando por vencimento e id.
     */
    private Map<Long, Integer> numerarParcelas(final List<BoletosPrefeitura> boletos) {
        List<BoletosPrefeitura> ordenados = boletos.stream()
                .sorted(Comparator
                        .comparing(BoletosPrefeitura::getDataVencimento,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(BoletosPrefeitura::getId,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        Map<Long, Integer> numeros = new HashMap<>();
        for (int indice = 0; indice < ordenados.size(); indice++) {
            BoletosPrefeitura boleto = ordenados.get(indice);
            numeros.put(boleto.getId(), boleto.getNumeroParcela() != null
                    ? boleto.getNumeroParcela()
                    : indice + 1);
        }
        return numeros;
    }
}
