package br.com.ifba.boleto.dto;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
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
public class BoletosPrefeituraGetResponseDto {

    @JsonProperty(value = "id")
    private Long id;

    @JsonProperty(value = "numeroCodigoBarras")
    private String numeroCodigoBarras;

    @JsonProperty(value = "valorBoleto")
    private BigDecimal valorBoleto;

    @JsonProperty(value = "dataVencimento")
    private LocalDate dataVencimento;

    @JsonProperty(value = "numeroParcela")
    private Integer numeroParcela;

    @JsonProperty(value = "status")
    private String status;

    @JsonProperty(value = "ativo")
    private Boolean ativo;

    @JsonProperty(value = "lancamentoId")
    private Long lancamentoId;

    public static BoletosPrefeituraGetResponseDto deEntidade(BoletosPrefeitura boleto) {
        if (boleto == null) {
            return null;
        }
        Long idLancamento = boleto.getLancamentoImposto() != null
            ? boleto.getLancamentoImposto().getId()
            : null;
        return new BoletosPrefeituraGetResponseDto(
            boleto.getId(),
            boleto.getNumeroCodigoBarras(),
            boleto.getValorBoleto(),
            boleto.getDataVencimento(),
            boleto.getNumeroParcela(),
            boleto.getStatus(),
            boleto.getAtivo(),
            idLancamento
        );
    }
}
