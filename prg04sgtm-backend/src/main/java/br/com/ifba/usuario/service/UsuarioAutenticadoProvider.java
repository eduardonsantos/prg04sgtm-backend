package br.com.ifba.usuario.service;

import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Recupera o usuário autenticado a partir do token JWT (SecurityContext).
 * Usado para preencher o operador de pagamentos sem aceitar usuarioId no payload.
 */
@Component
@RequiredArgsConstructor
public class UsuarioAutenticadoProvider {

    private final UsuarioRepository usuarioRepository;

    public Usuario get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null) {
            throw new BusinessException("Usuário autenticado não encontrado.");
        }
        return usuarioRepository.findByLogin(authentication.getName())
                .orElseThrow(() -> new BusinessException("Usuário autenticado não encontrado."));
    }
}
