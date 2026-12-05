package br.com.ifba.boleto.dto;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.lancamento.entity.LancamentoImposto;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BoletosPrefeituraPutRequestDto {

    @NotNull(message = "O ID é obrigatório para atualização.")
    @JsonProperty(value = "id")
    private Long id;

    @Size(max = 44, message = "O código de barras deve ter no máximo 44 caracteres!")
    @JsonProperty(value = "numeroCodigoBarras")
    private String numeroCodigoBarras;

    @NotNull(message = "O valor do boleto é obrigatório")
    @Positive(message = "O valor do boleto deve ser maior que zero")
    @JsonProperty(value = "valorBoleto")
    private Double valorBoleto;

    @NotNull(message = "A data de vencimento é obrigatória")
    @JsonProperty(value = "dataVencimento")
    private LocalDate dataVencimento;

    @JsonProperty(value = "status")
    private String status;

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
