package br.com.ifba.endereco.dto;

import br.com.ifba.endereco.entity.Endereco;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para transferência de dados de Endereço.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class EnderecoDto {

    @NotBlank(message = "O logradouro é obrigatório")
    @JsonProperty(value = "logradouro")
    private String logradouro;

    @NotBlank(message = "O número é obrigatório")
    @JsonProperty(value = "numero")
    private String numero;

    @JsonProperty(value = "complemento")
    private String complemento;

    @NotBlank(message = "O bairro é obrigatório")
    @JsonProperty(value = "bairro")
    private String bairro;

    @NotBlank(message = "A cidade é obrigatória")
    @JsonProperty(value = "cidade")
    private String cidade;

    @NotBlank(message = "O estado deve conter 2 caracteres (UF)")
    @Size(min = 2, max = 2, message = "O estado deve ter exatamente 2 caracteres")
    @JsonProperty(value = "estado")
    private String estado;

    @NotBlank(message = "O CEP é obrigatório")
    @Pattern(regexp = "\\d{8}", message = "O CEP deve conter exatamente 8 dígitos numéricos")
    @JsonProperty(value = "cep")
    private String cep;

    public Endereco paraEntidade() {
        Endereco endereco = new Endereco();
        endereco.setLogradouro(this.logradouro);
        endereco.setNumero(this.numero);
        endereco.setComplemento(this.complemento);
        endereco.setBairro(this.bairro);
        endereco.setCidade(this.cidade);
        endereco.setEstado(this.estado);
        endereco.setCep(this.cep);
        return endereco;
    }

    public static EnderecoDto deEntidade(Endereco endereco) {
        if (endereco == null) {
            return null;
        }
        return new EnderecoDto(
            endereco.getLogradouro(),
            endereco.getNumero(),
            endereco.getComplemento(),
            endereco.getBairro(),
            endereco.getCidade(),
            endereco.getEstado(),
            endereco.getCep()
        );
    }
}
