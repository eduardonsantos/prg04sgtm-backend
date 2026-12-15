package br.com.ifba.imovel.dto;

import br.com.ifba.endereco.dto.EnderecoDto;
import br.com.ifba.imovel.entity.Imovel;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de resposta para Imóvel.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ImovelGetResponseDto {

    @JsonProperty(value = "id")
    private Long id;

    @JsonProperty(value = "inscricaoImobiliaria")
    private String inscricaoImobiliaria;

    @JsonProperty(value = "areaTerreno")
    private BigDecimal areaTerreno;

    @JsonProperty(value = "areaConstruida")
    private BigDecimal areaConstruida;

    @JsonProperty(value = "valorVenal")
    private BigDecimal valorVenal;

    @JsonProperty(value = "ativo")
    private Boolean ativo;

    @JsonProperty(value = "contribuinteId")
    private Long contribuinteId;

    @JsonProperty(value = "contribuinteNome")
    private String contribuinteNome;

    @JsonProperty(value = "endereco")
    private EnderecoDto endereco;

    @JsonProperty(value = "latitude")
    private Double latitude;

    @JsonProperty(value = "longitude")
    private Double longitude;

    public static ImovelGetResponseDto deEntidade(Imovel imovel) {
        if (imovel == null) {
            return null;
        }
        Long contribuinteId = imovel.getContribuinte() != null ? imovel.getContribuinte().getId() : null;
        String contribuinteNome = imovel.getContribuinte() != null ? imovel.getContribuinte().getNome() : null;
        return new ImovelGetResponseDto(
            imovel.getId(),
            imovel.getInscricaoImobiliaria(),
            imovel.getAreaTerreno(),
            imovel.getAreaConstruida(),
            imovel.getValorVenal(),
            imovel.getAtivo(),
            contribuinteId,
            contribuinteNome,
            EnderecoDto.deEntidade(imovel.getEndereco()),
            imovel.getLatitude(),
            imovel.getLongitude()
        );
    }
}
