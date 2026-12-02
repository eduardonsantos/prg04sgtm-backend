package br.com.ifba.boleto.dto;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de resposta para Boleto da Prefeitura.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BoletosPrefeituraResponseDto {

    @JsonProperty(value = "id")
    private Long id;

    @JsonProperty(value = "numeroCodigoBarras")
    private String numeroCodigoBarras;

    @JsonProperty(value = "valorBoleto")
    private Double valorBoleto;

    @JsonProperty(value = "dataVencimento")
    private LocalDate dataVencimento;

    @JsonProperty(value = "status")
    private String status;

    @JsonProperty(value = "ativo")
    private Boolean ativo;

    @JsonProperty(value = "lancamentoId")
    private Long lancamentoId;

    public static BoletosPrefeituraResponseDto deEntidade(BoletosPrefeitura boleto) {
        if (boleto == null) {
            return null;
        }
        Long idLancamento = boleto.getLancamentoImposto() != null
            ? boleto.getLancamentoImposto().getId()
            : null;
        return new BoletosPrefeituraResponseDto(
            boleto.getId(),
            boleto.getNumeroCodigoBarras(),
            boleto.getValorBoleto(),
            boleto.getDataVencimento(),
            boleto.getStatus(),
            boleto.getAtivo(),
            idLancamento
        );
    }
}
