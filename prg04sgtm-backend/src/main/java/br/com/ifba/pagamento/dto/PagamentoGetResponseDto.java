package br.com.ifba.pagamento.dto;

import br.com.ifba.pagamento.entity.Pagamento;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de resposta para Pagamento.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PagamentoGetResponseDto {

    @JsonProperty(value = "id")
    private Long id;

    @JsonProperty(value = "dataPagamento")
    private LocalDate dataPagamento;

    @JsonProperty(value = "valorPago")
    private BigDecimal valorPago;

    @JsonProperty(value = "status")
    private String status;

    @JsonProperty(value = "ativo")
    private Boolean ativo;

    @JsonProperty(value = "boletoId")
    private Long boletoId;

    @JsonProperty(value = "usuarioId")
    private Long usuarioId;

    @JsonProperty(value = "usuarioNome")
    private String usuarioNome;

    public static PagamentoGetResponseDto deEntidade(Pagamento pagamento) {
        if (pagamento == null) {
            return null;
        }
        Long boletoId = pagamento.getBoletoPrefeitura() != null
            ? pagamento.getBoletoPrefeitura().getId()
            : null;
        Long usuarioId = pagamento.getUsuario() != null ? pagamento.getUsuario().getId() : null;
        String usuarioNome = pagamento.getUsuario() != null ? pagamento.getUsuario().getNome() : null;

        return new PagamentoGetResponseDto(
            pagamento.getId(),
            pagamento.getDataPagamento(),
            pagamento.getValorPago(),
            pagamento.getStatus(),
            pagamento.getAtivo(),
            boletoId,
            usuarioId,
            usuarioNome
        );
    }
}
