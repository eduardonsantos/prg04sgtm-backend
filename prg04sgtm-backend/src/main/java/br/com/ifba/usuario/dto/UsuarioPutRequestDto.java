package br.com.ifba.usuario.dto;

import br.com.ifba.usuario.entity.Usuario;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UsuarioPutRequestDto {

    @NotNull(message = "O ID é obrigatório para atualização.")
    @JsonProperty(value = "id")
    private Long id;

    @NotBlank(message = "O nome do usuário é obrigatório")
    @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres")
    @JsonProperty(value = "nome")
    private String nome;

    @NotBlank(message = "O login de acesso é obrigatório")
    @Size(min = 4, max = 30, message = "O login deve ter entre 4 e 30 caracteres")
    @JsonProperty(value = "login")
    private String login;

    @NotBlank(message = "A senha de acesso é obrigatória")
    @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,}$", message = "A senha deve conter pelo menos uma letra e um número.")
    @JsonProperty(value = "senha")
    private String senha;

    @NotBlank(message = "O nível de acesso é obrigatório")
    @Pattern(regexp = "ADMIN|FISCAL|ATENDENTE", flags = Pattern.Flag.CASE_INSENSITIVE, message = "O nível de acesso deve ser: ADMIN, FISCAL ou ATENDENTE")
    @JsonProperty(value = "nivelAcesso")
    private String nivelAcesso;

    public Usuario paraEntidade() {
        Usuario usuario = new Usuario();
        usuario.setNome(this.nome);
        usuario.setLogin(this.login);
        usuario.setSenha(this.senha);
        usuario.setNivelAcesso(this.nivelAcesso);
        usuario.setAtivo(true);
        return usuario;
    }
}
