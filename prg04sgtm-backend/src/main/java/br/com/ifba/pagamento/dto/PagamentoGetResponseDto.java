package br.com.ifba.pagamento.dto;

import br.com.ifba.pagamento.entity.Pagamento;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

    @JsonProperty(value = "numeroParcela")
    private Integer numeroParcela;

    @JsonProperty(value = "totalParcelas")
    private Integer totalParcelas;

    @JsonProperty(value = "dataVencimento")
    private LocalDate dataVencimento;

    @JsonProperty(value = "contribuinteNome")
    private String contribuinteNome;

    @JsonProperty(value = "usuarioId")
    private Long usuarioId;

    @JsonProperty(value = "usuarioNome")
    private String usuarioNome;

    @JsonProperty(value = "meioPagamento")
    private String meioPagamento;

    @JsonProperty(value = "codigoAutenticacao")
    private String codigoAutenticacao;

    @JsonProperty(value = "motivoEstorno")
    private String motivoEstorno;

    @JsonProperty(value = "estornadoPor")
    private String estornadoPor;

    @JsonProperty(value = "estornadoEm")
    private LocalDateTime estornadoEm;

    public static PagamentoGetResponseDto deEntidade(Pagamento pagamento) {
        if (pagamento == null) {
            return null;
        }
        Long boletoId = pagamento.getBoletoPrefeitura() != null
            ? pagamento.getBoletoPrefeitura().getId()
            : null;
        Integer numeroParcela = pagamento.getBoletoPrefeitura() != null
            ? pagamento.getBoletoPrefeitura().getNumeroParcela()
            : null;
        LocalDate dataVencimento = pagamento.getBoletoPrefeitura() != null
            ? pagamento.getBoletoPrefeitura().getDataVencimento()
            : null;
        Integer totalParcelas = null;
        String contribuinteNome = null;
        if (pagamento.getBoletoPrefeitura() != null
                && pagamento.getBoletoPrefeitura().getLancamentoImposto() != null) {
            totalParcelas = pagamento.getBoletoPrefeitura()
                .getLancamentoImposto().getBoletos().size();
            if (pagamento.getBoletoPrefeitura().getLancamentoImposto().getImovel() != null
                    && pagamento.getBoletoPrefeitura().getLancamentoImposto()
                        .getImovel().getContribuinte() != null) {
                contribuinteNome = pagamento.getBoletoPrefeitura().getLancamentoImposto()
                    .getImovel().getContribuinte().getNome();
            }
        }
        Long usuarioId = pagamento.getUsuario() != null ? pagamento.getUsuario().getId() : null;
        String usuarioNome = pagamento.getUsuario() != null ? pagamento.getUsuario().getNome() : null;

        return new PagamentoGetResponseDto(
            pagamento.getId(),
            pagamento.getDataPagamento(),
            pagamento.getValorPago(),
            pagamento.getStatus(),
            pagamento.getAtivo(),
            boletoId,
            numeroParcela,
            totalParcelas,
            dataVencimento,
            contribuinteNome,
            usuarioId,
            usuarioNome,
            pagamento.getMeioPagamento(),
            pagamento.getCodigoAutenticacao(),
            pagamento.getMotivoEstorno(),
            pagamento.getEstornadoPor(),
            pagamento.getEstornadoEm()
        );
    }
}
