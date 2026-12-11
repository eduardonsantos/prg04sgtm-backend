package br.com.ifba.imposto.entity;

import br.com.ifba.imovel.entity.Imovel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entidade que representa o Imposto IPTU com suas alíquotas de cálculo.
 *
 * @author eduar
 */
@Entity
@Table(name = "tb_imposto_iptu")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Setter
public class ImpostoIPTU extends Imposto implements Serializable {

    @Column(nullable = false, precision = 8, scale = 4)
    private BigDecimal aliquotaTerreno;

    @Column(nullable = false, precision = 8, scale = 4)
    private BigDecimal aliquotaConstrucao;

    private static final BigDecimal CEM = new BigDecimal("100");

    @Override
    public BigDecimal calcularImposto(Imovel imovel,
            BigDecimal valorM2Terreno, BigDecimal valorM2Construcao) {

        BigDecimal valorVenalTotal = imovel.getValorVenal();
        if (valorVenalTotal == null || valorVenalTotal.compareTo(BigDecimal.ZERO) <= 0) {
            valorVenalTotal = imovel.calcularValorVenal(valorM2Terreno, valorM2Construcao);
        }

        // REGRA DE NEGÓCIO DA PREFEITURA
        // Verifica se o imóvel possui alguma construção
        BigDecimal aliquota;
        if (imovel.getAreaConstruida() != null
                && imovel.getAreaConstruida().compareTo(BigDecimal.ZERO) > 0) {
            aliquota = this.aliquotaConstrucao;
        } else {
            aliquota = this.aliquotaTerreno;
        }

        return valorVenalTotal
                .multiply(aliquota)
                .divide(CEM, 2, RoundingMode.HALF_EVEN);
    }
}
