package br.com.ifba.pagamento.dto;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.pagamento.entity.Pagamento;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PagamentoPostRequestDto {

    @NotNull(message = "O ID do boleto é obrigatório")
    @JsonProperty(value = "boletoId")
    private Long boletoId;

    @NotNull(message = "O valor pago é obrigatório")
    @Positive(message = "O valor pago deve ser maior que zero")
    @Digits(integer = 13, fraction = 2, message = "O valor pago deve ter no máximo 2 casas decimais")
    @JsonProperty(value = "valorPago")
    private BigDecimal valorPago;

    @PastOrPresent(message = "A data do pagamento não pode ser futura")
    @JsonProperty(value = "dataPagamento")
    private LocalDate dataPagamento;

    public Pagamento paraEntidade() {
        Pagamento pagamento = new Pagamento();
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        boleto.setId(this.boletoId);
        pagamento.setBoletoPrefeitura(boleto);
        pagamento.setValorPago(this.valorPago);
        pagamento.setDataPagamento(this.dataPagamento);
        return pagamento;
    }
}
