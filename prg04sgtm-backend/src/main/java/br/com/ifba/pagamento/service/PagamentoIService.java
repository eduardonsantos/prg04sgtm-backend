package br.com.ifba.pagamento.service;

import br.com.ifba.pagamento.entity.Pagamento;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Contrato de negócio para as operações de Pagamento.
 *
 * @author Sistema de Tributos
 */
public interface PagamentoIService {

    Pagamento salvar(Pagamento pagamento);

    Pagamento atualizar(Long id, Pagamento pagamento);

    Pagamento buscarPorId(Long id);

    Page<Pagamento> findAll(Pageable pageable, boolean incluirEstornados);

    List<Pagamento> listarPorUsuario(Long usuarioId);

    void estornar(Long id);

    void estornar(Long id, String motivo);
}
