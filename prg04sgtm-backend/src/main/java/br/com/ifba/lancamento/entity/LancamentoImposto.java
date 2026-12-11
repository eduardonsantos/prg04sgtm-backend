package br.com.ifba.lancamento.entity;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.imposto.entity.Imposto;
import br.com.ifba.infrastructure.entity.PersistenceEntity;
import br.com.ifba.imovel.entity.Imovel;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.UnaryOperator;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entidade que representa um Lançamento de Imposto sobre um Imóvel.
 *
 * @author Sistema de Tributos
 */
@Entity
@Table(name = "tb_lancamento_imposto")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Setter
public class LancamentoImposto extends PersistenceEntity implements Serializable {

    @Column(nullable = false)
    private Integer ano;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal valorTotalCalculado;

    @Column(nullable = false)
    private LocalDate dataLancamento;

    @Column(nullable = false)
    private Boolean ativo = true;

    /** Sujeito passivo à época do fato gerador (snapshot). */
    @ManyToOne
    @JoinColumn(name = "contribuinte_id")
    private Contribuinte contribuinte;

    /** Snapshot do valor venal usado no cálculo. */
    @Column(name = "valor_venal_calculado", precision = 15, scale = 2)
    private BigDecimal valorVenalCalculado;

    /** Snapshot da alíquota aplicada no cálculo. */
    @Column(name = "aliquota_aplicada", precision = 8, scale = 4)
    private BigDecimal aliquotaAplicada;

    /** Rel. 5 — Qual imóvel está sendo tributado neste lançamento. */
    @ManyToOne
    @JoinColumn(name = "imovel_id", nullable = false)
    private Imovel imovel;

    /** Rel. 4 — Qual tipo de imposto foi aplicado (ex: IPTU). */
    @ManyToOne
    @JoinColumn(name = "imposto_id", nullable = false)
    private Imposto imposto;

    @OneToMany(mappedBy = "lancamentoImposto", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BoletosPrefeitura> boletos = new ArrayList<>();

    public void processarLancamento(Imovel imovel, Imposto imposto,
            BigDecimal valorM2Terreno, BigDecimal valorM2Construcao, Integer ano) {
        this.imovel              = imovel;
        this.imposto             = imposto;
        this.ano                 = ano != null ? ano : LocalDate.now().getYear();
        this.dataLancamento      = LocalDate.now();
        this.contribuinte        = imovel.getContribuinte();
        this.valorVenalCalculado = imposto
                .valorVenalBase(imovel, valorM2Terreno, valorM2Construcao)
                .setScale(2, RoundingMode.HALF_EVEN);
        this.aliquotaAplicada    = imposto.aliquotaAplicada(imovel);
        this.valorTotalCalculado = imposto.calcularImposto(imovel, valorM2Terreno, valorM2Construcao)
                .setScale(2, RoundingMode.HALF_EVEN);
    }

    // quantidadeParcelas número de parcelas a gerar (1–12)
    // ajusteVencimento aplica o calendário de dias úteis às datas geradas
    public void gerarBoletosPrefeitura(Integer quantidadeParcelas,
            IntFunction<String> geradorCodigoBarras,
            UnaryOperator<LocalDate> ajusteVencimento) {
        this.boletos.clear();

        UnaryOperator<LocalDate> ajuste = ajusteVencimento != null
                ? ajusteVencimento
                : data -> data;

        BigDecimal total = this.valorTotalCalculado.setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal divisor = BigDecimal.valueOf(quantidadeParcelas);
        // Divisão truncada: o resíduo de centavos é somado à primeira parcela,
        // garantindo que a soma das parcelas seja exatamente igual ao total.
        BigDecimal valorBase = total.divide(divisor, 2, RoundingMode.DOWN);
        BigDecimal resto = total.subtract(valorBase.multiply(divisor));

        for (int i = 1; i <= quantidadeParcelas; i++) {
            BoletosPrefeitura boleto = new BoletosPrefeitura();
            boleto.setNumeroCodigoBarras(geradorCodigoBarras.apply(i));
            boleto.setValorBoleto(i == 1 ? valorBase.add(resto) : valorBase);
            boleto.setNumeroParcela(i);
            boleto.setDataVencimento(ajuste.apply(LocalDate.now().plusMonths(i)));
            boleto.setStatus("PENDENTE");
            boleto.setAtivo(true);
            boleto.setLancamentoImposto(this);
            this.boletos.add(boleto);
        }
    }

    /**
     * Transição de domínio rico: inativação lógica do lançamento.
     */
    public void inativar() {
        this.ativo = false;
        if (this.boletos != null) {
            this.boletos.forEach(b -> b.setAtivo(false));
        }
    }

    /**
     * Transição de domínio rico: reativação do lançamento.
     */
    public void ativar() {
        this.ativo = true;
    }
}
