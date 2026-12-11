package br.com.ifba.imposto.entity;

import br.com.ifba.imovel.entity.Imovel;
import br.com.ifba.infrastructure.entity.PersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entidade abstrata que representa um Imposto cadastrado na prefeitura.
 * Subclasses definem as regras específicas de cálculo (ex: IPTU).
 *
 * @author eduar
 */
@Entity
@Table(name = "tb_imposto")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Setter
public abstract class Imposto extends PersistenceEntity implements Serializable {

    @Column(nullable = false)
    protected String descricao;

    @Column(nullable = false)
    protected Integer anoExercicio;

    @Column(nullable = false)
    protected Boolean ativo = true;

    // Método abstrato exigido pelo UML.
    // Cada imposto filho (IPTU, ITBI, etc.) terá sua própria regra de cálculo.
    // Os valores de metro quadrado são parâmetros de configuração usados
    // apenas quando o imóvel não possui valor venal informado.
    public abstract BigDecimal calcularImposto(Imovel imovel,
            BigDecimal valorM2Terreno, BigDecimal valorM2Construcao);

    /**
     * Alíquota efetivamente aplicada ao imóvel no cálculo do imposto.
     */
    public abstract BigDecimal aliquotaAplicada(Imovel imovel);

    /**
     * Base de cálculo (valor venal) usada no lançamento: o valor venal do
     * imóvel quando informado; caso contrário, o cálculo pela metragem.
     */
    public BigDecimal valorVenalBase(Imovel imovel,
            BigDecimal valorM2Terreno, BigDecimal valorM2Construcao) {
        BigDecimal valorVenal = imovel.getValorVenal();
        if (valorVenal == null || valorVenal.compareTo(BigDecimal.ZERO) <= 0) {
            valorVenal = imovel.calcularValorVenal(valorM2Terreno, valorM2Construcao);
        }
        return valorVenal;
    }

    /**
     * Transição de domínio rico: inativação lógica do imposto.
     */
    public void inativar() {
        this.ativo = false;
    }

    /**
     * Transição de domínio rico: reativação do imposto.
     */
    public void ativar() {
        this.ativo = true;
    }
}
