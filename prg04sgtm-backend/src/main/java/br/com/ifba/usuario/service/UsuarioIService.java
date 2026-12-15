/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package br.com.ifba.usuario.service;

import br.com.ifba.usuario.dto.AlterarSenhaRequestDto;
import br.com.ifba.usuario.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 *
 * @author eduardo
 */
public interface UsuarioIService {
    Usuario salvar(Usuario usuario);
    Usuario atualizar(Long id, Usuario usuario);
    Usuario buscarPorId(Long id);
    Page<Usuario> findAll(Pageable pageable);
    void inativar(Long id);
    void alterarMinhaSenha(AlterarSenhaRequestDto dto);
    Usuario autenticar(String login, String senha);
}
