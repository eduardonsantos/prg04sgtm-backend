package br.com.ifba.pagamento.dto;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.pagamento.entity.Pagamento;
import br.com.ifba.usuario.entity.Usuario;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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

    @NotNull(message = "O ID do usuário operador é obrigatório")
    @JsonProperty(value = "usuarioId")
    private Long usuarioId;

    public Pagamento paraEntidade() {
        Pagamento pagamento = new Pagamento();
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        boleto.setId(this.boletoId);
        Usuario usuario = new Usuario();
        usuario.setId(this.usuarioId);
        pagamento.setBoletoPrefeitura(boleto);
        pagamento.setUsuario(usuario);
        return pagamento;
    }
}
