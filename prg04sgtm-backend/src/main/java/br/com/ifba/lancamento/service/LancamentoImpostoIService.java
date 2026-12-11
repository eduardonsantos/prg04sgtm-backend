package br.com.ifba.lancamento.service;

import br.com.ifba.lancamento.entity.LancamentoImposto;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Contrato de negócio para as operações de LancamentoImposto.
 *
 * @author Sistema de Tributos
 */
public interface LancamentoImpostoIService {

    LancamentoImposto salvar(LancamentoImposto lancamento, Integer quantidadeParcelas);

    LancamentoImposto salvar(LancamentoImposto lancamento, Integer quantidadeParcelas,
            boolean cotaUnica);

    LancamentoImposto atualizar(Long id, LancamentoImposto lancamento);

    LancamentoImposto buscarPorId(Long id);

    Page<LancamentoImposto> findAll(Pageable pageable);

    List<LancamentoImposto> findByImovel(Long imovelId);

    void inativar(Long id);
}
