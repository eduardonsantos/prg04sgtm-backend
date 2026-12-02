package br.com.ifba.imovel.dto;

import br.com.ifba.endereco.dto.EnderecoDto;
import br.com.ifba.imovel.entity.Imovel;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de resposta para Imóvel.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ImovelResponseDto {

    @JsonProperty(value = "id")
    private Long id;

    @JsonProperty(value = "inscricaoImobiliaria")
    private String inscricaoImobiliaria;

    @JsonProperty(value = "areaTerreno")
    private Double areaTerreno;

    @JsonProperty(value = "areaConstruida")
    private Double areaConstruida;

    @JsonProperty(value = "valorVenal")
    private Double valorVenal;

    @JsonProperty(value = "ativo")
    private Boolean ativo;

    @JsonProperty(value = "contribuinteId")
    private Long contribuinteId;

    @JsonProperty(value = "contribuinteNome")
    private String contribuinteNome;

    @JsonProperty(value = "endereco")
    private EnderecoDto endereco;

    public static ImovelResponseDto deEntidade(Imovel imovel) {
        if (imovel == null) {
            return null;
        }
        Long contribuinteId = imovel.getContribuinte() != null ? imovel.getContribuinte().getId() : null;
        String contribuinteNome = imovel.getContribuinte() != null ? imovel.getContribuinte().getNome() : null;
        return new ImovelResponseDto(
            imovel.getId(),
            imovel.getInscricaoImobiliaria(),
            imovel.getAreaTerreno(),
            imovel.getAreaConstruida(),
            imovel.getValorVenal(),
            imovel.getAtivo(),
            contribuinteId,
            contribuinteNome,
            EnderecoDto.deEntidade(imovel.getEndereco())
        );
    }
}
