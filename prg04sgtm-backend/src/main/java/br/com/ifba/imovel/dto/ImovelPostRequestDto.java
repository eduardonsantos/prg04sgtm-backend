package br.com.ifba.imovel.dto;

import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.endereco.dto.EnderecoDto;
import br.com.ifba.imovel.entity.Imovel;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ImovelPostRequestDto {

    @NotBlank(message = "A inscrição imobiliária é obrigatória")
    @JsonProperty(value = "inscricaoImobiliaria")
    private String inscricaoImobiliaria;

    @NotNull(message = "A área do terreno é obrigatória")
    @Positive(message = "A área do terreno deve ser maior que zero")
    @JsonProperty(value = "areaTerreno")
    private BigDecimal areaTerreno;

    @NotNull(message = "A área construída é obrigatória")
    @PositiveOrZero(message = "A área construída não pode ser negativa!")
    @JsonProperty(value = "areaConstruida")
    private BigDecimal areaConstruida;

    @PositiveOrZero(message = "O valor venal não pode ser negativo")
    @JsonProperty(value = "valorVenal")
    private BigDecimal valorVenal;

    @NotNull(message = "O ID do contribuinte proprietário é obrigatório")
    @JsonProperty(value = "contribuinteId")
    private Long contribuinteId;

    @NotNull(message = "Os dados de endereço do imóvel são obrigatórios")
    @Valid
    @JsonProperty(value = "endereco")
    private EnderecoDto endereco;

    @DecimalMin(value = "-90.0", message = "A latitude deve estar entre -90.0 e 90.0")
    @DecimalMax(value = "90.0", message = "A latitude deve estar entre -90.0 e 90.0")
    @JsonProperty(value = "latitude")
    private Double latitude;

    @DecimalMin(value = "-180.0", message = "A longitude deve estar entre -180.0 e 180.0")
    @DecimalMax(value = "180.0", message = "A longitude deve estar entre -180.0 e 180.0")
    @JsonProperty(value = "longitude")
    private Double longitude;

    public ImovelPostRequestDto(
            String inscricaoImobiliaria,
            BigDecimal areaTerreno,
            BigDecimal areaConstruida,
            BigDecimal valorVenal,
            Long contribuinteId,
            EnderecoDto endereco) {
        this(inscricaoImobiliaria, areaTerreno, areaConstruida, valorVenal,
                contribuinteId, endereco, null, null);
    }

    public Imovel paraEntidade() {
        Imovel imovel = new Imovel();
        imovel.setInscricaoImobiliaria(this.inscricaoImobiliaria);
        imovel.setAreaTerreno(this.areaTerreno);
        imovel.setAreaConstruida(this.areaConstruida);
        imovel.setValorVenal(this.valorVenal);
        imovel.setAtivo(true);
        imovel.setLatitude(this.latitude);
        imovel.setLongitude(this.longitude);
        if (this.contribuinteId != null) {
            Contribuinte contribuinte = new Contribuinte();
            contribuinte.setId(this.contribuinteId);
            imovel.setContribuinte(contribuinte);
        }
        if (this.endereco != null) {
            imovel.setEndereco(this.endereco.paraEntidade());
        }
        return imovel;
    }
}
