package br.com.ifba.usuario.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resposta do login: token JWT e dados básicos do usuário autenticado.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponseDto {

    @JsonProperty(value = "token")
    private String token;

    @JsonProperty(value = "nome")
    private String nome;

    @JsonProperty(value = "nivelAcesso")
    private String nivelAcesso;
}
