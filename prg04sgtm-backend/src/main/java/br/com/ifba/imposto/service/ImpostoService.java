/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package br.com.ifba.imposto.service;

import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.infrastructure.exception.ResourceNotFoundException;

import br.com.ifba.imposto.entity.Imposto;
import br.com.ifba.imposto.entity.ImpostoIPTU;
import br.com.ifba.imposto.repository.ImpostoRepository;
import br.com.ifba.infrastructure.util.ExercicioFiscal;
import br.com.ifba.infrastructure.util.StringUtil;
import br.com.ifba.lancamento.repository.LancamentoImpostoRepository;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author eduar
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ImpostoService implements ImpostoIService {

    private final ImpostoRepository impostoRepository;

    private final LancamentoImpostoRepository lancamentoRepository;

    private static final Logger log = LoggerFactory.getLogger(ImpostoService.class);

    @Override
    public Imposto salvar(Imposto imposto) {
        log.info("Salvando novo imposto.");
        if (imposto == null || imposto.getId() != null) {
            throw new BusinessException("Dados inválidos para criação.");
        }
        validarImposto(imposto);
        validarIptuUnicoPorExercicio(imposto);
        return impostoRepository.save(imposto);
    }

    @Override
    public Imposto atualizar(Long id, Imposto dadosNovos) {
        log.info("Atualizando imposto ID: {}", id);
        if (id == null || dadosNovos == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        Imposto impostoExistente = buscarPorId(id);

        validarAlteracaoProtegida(impostoExistente, dadosNovos);

        impostoExistente.setDescricao(dadosNovos.getDescricao());
        impostoExistente.setAnoExercicio(dadosNovos.getAnoExercicio());

        // Se for especificamente um IPTU, atualiza os campos extras
        if (impostoExistente instanceof ImpostoIPTU && dadosNovos instanceof ImpostoIPTU) {
            ImpostoIPTU iptuExistente = (ImpostoIPTU) impostoExistente;
            ImpostoIPTU iptuNovo = (ImpostoIPTU) dadosNovos;

            iptuExistente.setAliquotaTerreno(iptuNovo.getAliquotaTerreno());
            iptuExistente.setAliquotaConstrucao(iptuNovo.getAliquotaConstrucao());
        }

        validarImposto(impostoExistente);
        validarIptuUnicoPorExercicio(impostoExistente);
        return impostoRepository.save(impostoExistente);
    }

    @Override
    public Imposto buscarPorId(Long id) {
        if (id == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        Imposto imposto = impostoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recurso não encontrado."));
        if (!Boolean.TRUE.equals(imposto.getAtivo())) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        return imposto;
    }

    @Override
    public Page<Imposto> findAll(Pageable pageable) {
        return impostoRepository.findByAtivoTrue(pageable);
    }

    @Override
    public void inativar(Long id) {
        log.info("Inativando imposto ID: {}", id);
        Imposto imposto = buscarPorId(id);
        if (lancamentoRepository.existsByImpostoIdAndAtivoTrue(id)) {
            throw new BusinessException(
                    "Não é possível inativar um imposto com lançamentos ativos vinculados.");
        }
        imposto.inativar();
        impostoRepository.save(imposto);
    }

    /**
     * Ano de exercício e alíquotas não podem mudar depois de usados em
     * lançamentos ativos, para preservar o histórico tributário.
     */
    private void validarAlteracaoProtegida(Imposto existente, Imposto novo) {
        boolean anoAlterado =
                !Objects.equals(existente.getAnoExercicio(), novo.getAnoExercicio());
        boolean aliquotasAlteradas = false;
        if (existente instanceof ImpostoIPTU iptuExistente
                && novo instanceof ImpostoIPTU iptuNovo) {
            aliquotasAlteradas =
                    valorDiferente(iptuExistente.getAliquotaTerreno(),
                            iptuNovo.getAliquotaTerreno())
                    || valorDiferente(iptuExistente.getAliquotaConstrucao(),
                            iptuNovo.getAliquotaConstrucao());
        }
        if ((anoAlterado || aliquotasAlteradas)
                && lancamentoRepository.existsByImpostoIdAndAtivoTrue(existente.getId())) {
            throw new BusinessException(
                    "Não é possível alterar ano de exercício ou alíquotas de um imposto "
                    + "com lançamentos ativos vinculados.");
        }
    }

    private boolean valorDiferente(BigDecimal atual, BigDecimal novo) {
        if (atual == null || novo == null) {
            return atual != novo;
        }
        return atual.compareTo(novo) != 0;
    }

    /**
     * Só pode existir um IPTU ativo por exercício. Na edição o próprio registro
     * é ignorado na comparação.
     */
    private void validarIptuUnicoPorExercicio(Imposto imposto) {
        if (!(imposto instanceof ImpostoIPTU)
                || !Boolean.TRUE.equals(imposto.getAtivo())
                || imposto.getAnoExercicio() == null) {
            return;
        }
        boolean outroAtivo = impostoRepository
                .findByAnoExercicioAndAtivoTrue(imposto.getAnoExercicio()).stream()
                .filter(ImpostoIPTU.class::isInstance)
                .anyMatch(outro -> !Objects.equals(outro.getId(), imposto.getId()));
        if (outroAtivo) {
            throw new BusinessException(
                    "Já existe um IPTU ativo para o exercício "
                    + imposto.getAnoExercicio() + ".");
        }
    }

    // Validação centralizada
    private void validarImposto(Imposto imposto) {
        if (imposto == null) {
            throw new BusinessException("Dados do imposto não fornecidos.");
        }
        if (StringUtil.isNullOrEmpty(imposto.getDescricao())) {
            throw new BusinessException("A descrição do imposto é obrigatória.");
        }
        ExercicioFiscal.validarJanela(imposto.getAnoExercicio());

        // Validação específica caso seja um IPTU
        if (imposto instanceof ImpostoIPTU ) {
            ImpostoIPTU iptu = (ImpostoIPTU) imposto;
            if (iptu.getAliquotaTerreno() == null
                    || iptu.getAliquotaTerreno().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("A alíquota do terreno é inválida.");
            }
            if (iptu.getAliquotaConstrucao() == null
                    || iptu.getAliquotaConstrucao().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("A alíquota da construção é inválida.");
            }
        }
    }
}
