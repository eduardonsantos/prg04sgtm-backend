package br.com.ifba.imovel.service;

import br.com.ifba.imovel.entity.Imovel;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Contrato de negócio para as operações de Imovel.
 * Espelho de ContribuinteIService e UsuarioIService.
 */
public interface ImovelIService {

    Imovel salvar(Imovel imovel);

    Imovel atualizar(Long id, Imovel imovel);

    Imovel atualizar(Long id, Imovel imovel, boolean transferirComDebitos);

    Imovel buscarPorId(Long id);

    Page<Imovel> findAll(Pageable pageable);

    List<Imovel> listarPorContribuinteAtivo(Long contribuinteId);

    void inativar(Long id);
}
