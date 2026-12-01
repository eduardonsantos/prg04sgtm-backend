package br.com.ifba.pagamento.dto;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.pagamento.entity.Pagamento;
import br.com.ifba.usuario.entity.Usuario;
import jakarta.validation.constraints.NotNull;

public record PagamentoPutRequestDto(
    @NotNull(message = "O ID é obrigatório para atualização.")
    Long id,

    @NotNull(message = "O ID do boleto é obrigatório")
    Long boletoId,

    @NotNull(message = "O ID do usuário operador é obrigatório")
    Long usuarioId
) {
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
