package br.com.ifba.pagamento.dto;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.pagamento.entity.Pagamento;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Atualização de pagamento existente. A troca de boleto não é permitida:
 * use o estorno e registre um novo pagamento.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PagamentoPutRequestDto {

    @NotNull(message = "O ID é obrigatório para atualização.")
    @JsonProperty(value = "id")
    private Long id;

    @NotNull(message = "O ID do boleto é obrigatório")
    @JsonProperty(value = "boletoId")
    private Long boletoId;

    public Pagamento paraEntidade() {
        Pagamento pagamento = new Pagamento();
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        boleto.setId(this.boletoId);
        pagamento.setBoletoPrefeitura(boleto);
        return pagamento;
    }
}
