package br.com.ifba.boleto.entity;

import br.com.ifba.infrastructure.entity.PersistenceEntity;
import br.com.ifba.infrastructure.util.DiaUtil;
import br.com.ifba.infrastructure.util.GeradorDocumentos;
import br.com.ifba.lancamento.entity.LancamentoImposto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entidade que representa um Boleto da Prefeitura gerado para pagamento de impostos.
 *
 * @author eduardo
 */
@Entity
@Table(name = "tb_boleto_prefeitura")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Setter
public class BoletosPrefeitura extends PersistenceEntity implements Serializable, GeradorDocumentos {

    @Column(nullable = false, unique = true, length = 44)
    private String numeroCodigoBarras;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal valorBoleto;

    @Column(nullable = false)
    private LocalDate dataVencimento;

    /** Número da parcela (1..N). Nulo em registros legados. */
    @Column(name = "numero_parcela")
    private Integer numeroParcela;

    // Valores possíveis: "PENDENTE" | "PAGO" | "VENCIDO"
    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Boolean ativo = true;

    @Version
    private Long version = 0L;

    @ManyToOne
    @JoinColumn(name = "lancamento_imposto_id", nullable = false)
    private LancamentoImposto lancamentoImposto;

    @PrePersist
    void aplicarDefaults() {
        if (this.ativo == null) {
            this.ativo = true;
        }
        if (this.version == null) {
            this.version = 0L;
        }
    }

    public Boolean verificarVencimento() {
        if (this.dataVencimento == null) {
            return false;
        }
        return LocalDate.now().isAfter(DiaUtil.proximoDiaUtil(this.dataVencimento));
    }

    public boolean estaPago() {
        return "PAGO".equals(this.status);
    }

    public boolean estaAtivo() {
        return Boolean.TRUE.equals(this.ativo);
    }

    /**
     * Transição de domínio rico: liquidação do boleto (quitar).
     */
    public void quitar() {
        this.status = "PAGO";
    }

    /**
     * Transição de domínio rico: estorno/reabertura do boleto.
     * Se o boleto já venceu, volta como VENCIDO; caso contrário, PENDENTE.
     */
    public void estornar() {
        this.status = verificarVencimento() ? "VENCIDO" : "PENDENTE";
    }

    /**
     * Marca como vencido um boleto em aberto cuja data já passou.
     */
    public void marcarVencido() {
        if ("PENDENTE".equals(this.status) && verificarVencimento()) {
            this.status = "VENCIDO";
        }
    }

    /**
     * Transição de domínio rico: inativação lógica do boleto.
     */
    public void inativar() {
        this.ativo = false;
    }

    public void atualizarStatusParaPago() {
        quitar();
    }

    @Override
    public void imprimir() {
        System.out.printf(
            "========== BOLETO PREFEITURA ==========%n" +
            "Cód. Barras : %s%n"                        +
            "Valor       : R$ %.2f%n"                   +
            "Vencimento  : %s%n"                        +
            "Status      : %s%n"                        +
            "=======================================%n",
            numeroCodigoBarras, valorBoleto, dataVencimento, status
        );
    }
}
