package br.com.ifba.boleto.dto;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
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

    @NotNull(message = "O valor do boleto é obrigatório")
    @Positive(message = "O valor do boleto deve ser maior que zero")
    @JsonProperty(value = "valorBoleto")
    private BigDecimal valorBoleto;

    @NotNull(message = "A data de vencimento é obrigatória")
    @JsonProperty(value = "dataVencimento")
    private LocalDate dataVencimento;

    @JsonProperty(value = "status")
    private String status;

    public BoletosPrefeitura paraEntidade() {
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        boleto.setValorBoleto(this.valorBoleto);
        boleto.setDataVencimento(this.dataVencimento);
        boleto.setStatus(this.status != null ? this.status : "PENDENTE");
        boleto.setAtivo(true);
        return boleto;
    }
}
