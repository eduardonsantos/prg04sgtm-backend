package br.com.ifba.imposto.dto;

import br.com.ifba.imposto.entity.Imposto;
import br.com.ifba.imposto.entity.ImpostoIPTU;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de resposta para Imposto.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ImpostoResponseDto {

    @JsonProperty(value = "id")
    private Long id;

    @JsonProperty(value = "descricao")
    private String descricao;

    @JsonProperty(value = "anoExercicio")
    private Integer anoExercicio;

    @JsonProperty(value = "aliquotaTerreno")
    private Double aliquotaTerreno;

    @JsonProperty(value = "aliquotaConstrucao")
    private Double aliquotaConstrucao;

    @JsonProperty(value = "ativo")
    private Boolean ativo;

    public static ImpostoResponseDto deEntidade(Imposto imposto) {
        if (imposto == null) {
            return null;
        }
        Double terreno = null;
        Double construcao = null;
        if (imposto instanceof ImpostoIPTU iptu) {
            terreno = iptu.getAliquotaTerreno();
            construcao = iptu.getAliquotaConstrucao();
        }
        return new ImpostoResponseDto(
            imposto.getId(),
            imposto.getDescricao(),
            imposto.getAnoExercicio(),
            terreno,
            construcao,
            imposto.getAtivo()
        );
    }
}
