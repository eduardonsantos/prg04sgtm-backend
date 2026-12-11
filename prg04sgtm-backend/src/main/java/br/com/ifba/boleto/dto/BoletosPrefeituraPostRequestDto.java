package br.com.ifba.boleto.dto;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.lancamento.entity.LancamentoImposto;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BoletosPrefeituraPostRequestDto {

    @Pattern(regexp = "\\d{44}", message = "O código de barras deve ter exatamente 44 dígitos numéricos")
    @JsonProperty(value = "numeroCodigoBarras")
    private String numeroCodigoBarras;

    @NotNull(message = "O valor do boleto é obrigatório")
    @Positive(message = "O valor do boleto deve ser maior que zero")
    @JsonProperty(value = "valorBoleto")
    private BigDecimal valorBoleto;

    @NotNull(message = "A data de vencimento é obrigatória")
    @JsonProperty(value = "dataVencimento")
    private LocalDate dataVencimento;

    @JsonProperty(value = "status")
    private String status;

    @NotNull(message = "O lançamento é obrigatório!")
    @JsonProperty(value = "lancamentoId")
    private Long lancamentoId;

    public BoletosPrefeitura paraEntidade() {
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        boleto.setNumeroCodigoBarras(this.numeroCodigoBarras);
        boleto.setValorBoleto(this.valorBoleto);
        boleto.setDataVencimento(this.dataVencimento);
        boleto.setStatus(this.status != null ? this.status : "PENDENTE");
        boleto.setAtivo(true);
        if (this.lancamentoId != null) {
            LancamentoImposto lancamento = new LancamentoImposto();
            lancamento.setId(this.lancamentoId);
            boleto.setLancamentoImposto(lancamento);
        }
        return boleto;
    }
}
