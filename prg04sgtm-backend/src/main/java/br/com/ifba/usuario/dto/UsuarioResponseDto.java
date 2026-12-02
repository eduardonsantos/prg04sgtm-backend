package br.com.ifba.usuario.dto;

import br.com.ifba.usuario.entity.Usuario;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de resposta para Usuário (sem expor a senha por segurança).
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UsuarioResponseDto {

    @JsonProperty(value = "id")
    private Long id;

    @JsonProperty(value = "nome")
    private String nome;

    @JsonProperty(value = "login")
    private String login;

    @JsonProperty(value = "nivelAcesso")
    private String nivelAcesso;

    @JsonProperty(value = "ativo")
    private Boolean ativo;

    public static UsuarioResponseDto deEntidade(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        return new UsuarioResponseDto(
            usuario.getId(),
            usuario.getNome(),
            usuario.getLogin(),
            usuario.getNivelAcesso(),
            usuario.getAtivo()
        );
    }
}
