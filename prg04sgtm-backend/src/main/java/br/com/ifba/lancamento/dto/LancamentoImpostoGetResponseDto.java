package br.com.ifba.lancamento.dto;

import br.com.ifba.lancamento.entity.LancamentoImposto;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de resposta para Lançamento de Imposto.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LancamentoImpostoGetResponseDto {

    @JsonProperty(value = "id")
    private Long id;

    @JsonProperty(value = "ano")
    private Integer ano;

    @JsonProperty(value = "valorTotalCalculado")
    private BigDecimal valorTotalCalculado;

    @JsonProperty(value = "dataLancamento")
    private LocalDate dataLancamento;

    @JsonProperty(value = "ativo")
    private Boolean ativo;

    @JsonProperty(value = "imovelId")
    private Long imovelId;

    @JsonProperty(value = "imovelInscricao")
    private String imovelInscricao;

    @JsonProperty(value = "impostoId")
    private Long impostoId;

    @JsonProperty(value = "impostoDescricao")
    private String impostoDescricao;

    @JsonProperty(value = "quantidadeBoletos")
    private Integer quantidadeBoletos;

    @JsonProperty(value = "contribuinteId")
    private Long contribuinteId;

    @JsonProperty(value = "valorVenalCalculado")
    private BigDecimal valorVenalCalculado;

    @JsonProperty(value = "aliquotaAplicada")
    private BigDecimal aliquotaAplicada;

    public static LancamentoImpostoGetResponseDto deEntidade(LancamentoImposto lancamento) {
        if (lancamento == null) {
            return null;
        }
        Long imovelId = lancamento.getImovel() != null ? lancamento.getImovel().getId() : null;
        String imovelInscricao = lancamento.getImovel() != null
            ? lancamento.getImovel().getInscricaoImobiliaria()
            : null;
        Long impostoId = lancamento.getImposto() != null ? lancamento.getImposto().getId() : null;
        String impostoDescricao = lancamento.getImposto() != null
            ? lancamento.getImposto().getDescricao()
            : null;
        int quantidadeBoletos = lancamento.getBoletos() != null ? lancamento.getBoletos().size() : 0;
        Long contribuinteId = lancamento.getContribuinte() != null
            ? lancamento.getContribuinte().getId()
            : null;

        return new LancamentoImpostoGetResponseDto(
            lancamento.getId(),
            lancamento.getAno(),
            lancamento.getValorTotalCalculado(),
            lancamento.getDataLancamento(),
            lancamento.getAtivo(),
            imovelId,
            imovelInscricao,
            impostoId,
            impostoDescricao,
            quantidadeBoletos,
            contribuinteId,
            lancamento.getValorVenalCalculado(),
            lancamento.getAliquotaAplicada()
        );
    }
}
