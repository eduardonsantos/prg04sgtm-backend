package br.com.ifba.contribuinte.service;

import br.com.ifba.contribuinte.entity.Contribuinte;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 *
 * @author eduar
 */
public interface ContribuinteIService {

    Contribuinte salvar(Contribuinte contribuinte);
    Contribuinte atualizar(Long id, Contribuinte contribuinte);
    Contribuinte buscarPorId(Long id);
    Page<Contribuinte> findAll(Pageable pageable);
    void inativar(Long id);
}
