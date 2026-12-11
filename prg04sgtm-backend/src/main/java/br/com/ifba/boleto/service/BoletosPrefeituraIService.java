package br.com.ifba.boleto.service;

import br.com.ifba.boleto.dto.ValorAtualizadoBoletoDto;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 
 * @author eduardo
 */
public interface BoletosPrefeituraIService {

    BoletosPrefeitura salvar(BoletosPrefeitura boleto);

    BoletosPrefeitura atualizar(Long id, BoletosPrefeitura boleto);

    BoletosPrefeitura buscarPorId(Long id);

    Page<BoletosPrefeitura> findAll(Pageable pageable);

    List<BoletosPrefeitura> listarPorLancamento(Long lancamentoId);

    List<BoletosPrefeitura> listarPendentes();

    ValorAtualizadoBoletoDto valorAtualizado(Long id);

    BoletosPrefeitura atualizarStatus(Long id, String novoStatus);

    void inativar(Long id);
}
