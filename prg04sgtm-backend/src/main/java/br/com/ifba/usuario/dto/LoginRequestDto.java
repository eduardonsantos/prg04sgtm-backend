package br.com.ifba.usuario.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de requisição para autenticação de Usuário.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginRequestDto {

    @NotBlank(message = "O login é obrigatório")
    @JsonProperty(value = "login")
    private String login;

    @NotBlank(message = "A senha é obrigatória")
    @JsonProperty(value = "senha")
    private String senha;
}
