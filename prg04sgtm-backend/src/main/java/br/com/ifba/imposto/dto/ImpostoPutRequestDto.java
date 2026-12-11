package br.com.ifba.imposto.dto;

import br.com.ifba.imposto.entity.Imposto;
import br.com.ifba.imposto.entity.ImpostoIPTU;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ImpostoPutRequestDto {

    @NotNull(message = "O ID é obrigatório para atualização.")
    @JsonProperty(value = "id")
    private Long id;

    @NotBlank(message = "A descrição do imposto é obrigatória")
    @JsonProperty(value = "descricao")
    private String descricao;

    @NotNull(message = "O ano de exercício é obrigatório")
    @Min(value = 2000, message = "O ano de exercício deve ser a partir de 2000")
    @JsonProperty(value = "anoExercicio")
    private Integer anoExercicio;

    @NotNull(message = "A alíquota do terreno é obrigatória")
    @PositiveOrZero(message = "A alíquota do terreno deve ser maior ou igual a zero")
    @JsonProperty(value = "aliquotaTerreno")
    private BigDecimal aliquotaTerreno;

    @NotNull(message = "A alíquota da construção é obrigatória")
    @PositiveOrZero(message = "A alíquota da construção deve ser maior ou igual a zero")
    @JsonProperty(value = "aliquotaConstrucao")
    private BigDecimal aliquotaConstrucao;

    public Imposto paraEntidade() {
        ImpostoIPTU iptu = new ImpostoIPTU();
        iptu.setDescricao(this.descricao);
        iptu.setAnoExercicio(this.anoExercicio);
        iptu.setAliquotaTerreno(this.aliquotaTerreno);
        iptu.setAliquotaConstrucao(this.aliquotaConstrucao);
        iptu.setAtivo(true);
        return iptu;
    }
}
