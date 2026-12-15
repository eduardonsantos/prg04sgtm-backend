package br.com.ifba.usuario.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dados para o usuário autenticado alterar a própria senha.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AlterarSenhaRequestDto {

    @NotBlank(message = "A senha atual é obrigatória")
    @JsonProperty(value = "senhaAtual")
    private String senhaAtual;

    @NotBlank(message = "A nova senha é obrigatória")
    @JsonProperty(value = "novaSenha")
    private String novaSenha;
}
