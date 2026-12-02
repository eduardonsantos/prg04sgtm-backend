package br.com.ifba.contribuinte.dto;

import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.endereco.dto.EnderecoDto;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ContribuintePutRequestDto {

    @NotNull(message = "O ID é obrigatório para atualização.")
    @JsonProperty(value = "id")
    private Long id;

    @NotBlank(message = "O nome do contribuinte é obrigatório")
    @Size(min = 3, max = 150, message = "O nome deve ter entre 3 e 150 caracteres")
    @JsonProperty(value = "nome")
    private String nome;

    @NotBlank(message = "O CPF ou CNPJ é obrigatório")
    @JsonProperty(value = "cpfCnpj")
    private String cpfCnpj;

    @NotBlank(message = "O telefone é obrigatório")
    @JsonProperty(value = "telefone")
    private String telefone;

    @NotBlank(message = "O e-mail é obrigatório")
    @Email(message = "Informe um endereço de e-mail válido")
    @JsonProperty(value = "email")
    private String email;

    @NotNull(message = "Os dados de endereço são obrigatórios")
    @Valid
    @JsonProperty(value = "endereco")
    private EnderecoDto endereco;

    public Contribuinte paraEntidade() {
        Contribuinte entity = new Contribuinte();
        entity.setNome(this.nome);
        entity.setCpfCnpj(this.cpfCnpj);
        entity.setTelefone(this.telefone);
        entity.setEmail(this.email);
        entity.setAtivo(true);
        if (this.endereco != null) {
            entity.setEndereco(this.endereco.paraEntidade());
        }
        return entity;
    }
}
