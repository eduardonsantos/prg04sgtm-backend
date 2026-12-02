package br.com.ifba.contribuinte.dto;

import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.endereco.dto.EnderecoDto;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de resposta para Contribuinte.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ContribuinteResponseDto {

    @JsonProperty(value = "id")
    private Long id;

    @JsonProperty(value = "nome")
    private String nome;

    @JsonProperty(value = "cpfCnpj")
    private String cpfCnpj;

    @JsonProperty(value = "telefone")
    private String telefone;

    @JsonProperty(value = "email")
    private String email;

    @JsonProperty(value = "ativo")
    private Boolean ativo;

    @JsonProperty(value = "endereco")
    private EnderecoDto endereco;

    public static ContribuinteResponseDto deEntidade(Contribuinte entity) {
        if (entity == null) {
            return null;
        }
        return new ContribuinteResponseDto(
            entity.getId(),
            entity.getNome(),
            entity.getCpfCnpj(),
            entity.getTelefone(),
            entity.getEmail(),
            entity.getAtivo(),
            EnderecoDto.deEntidade(entity.getEndereco())
        );
    }
}
