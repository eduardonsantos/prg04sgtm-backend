package br.com.ifba.imposto.entity;

import br.com.ifba.imovel.entity.Imovel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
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

    @Column(nullable = false)
    private Double aliquotaTerreno;

    @Column(nullable = false)
    private Double aliquotaConstrucao;

    @Override
    public Double calcularImposto(Imovel imovel) {

        // O método calcularValorVenal() já foi definido na classe Imovel!
        Double valorVenalTotal = imovel.calcularValorVenal();

        Double valorImpostoFinal;

        // REGRA DE NEGÓCIO DA PREFEITURA
        // Verifica se o imóvel possui alguma construção
        if (imovel.getAreaConstruida() > 0.0) {

            // É um Imóvel Edificado (Casa, Loja, etc.)
            Double taxaEdificado = this.aliquotaConstrucao / 100.0;
            valorImpostoFinal = valorVenalTotal * taxaEdificado;

        } else {

            // A área construída é 0. Logo, é um Terreno Baldio
            Double taxaTerreno = this.aliquotaTerreno / 100.0;
            valorImpostoFinal = valorVenalTotal * taxaTerreno;
        }
        return valorImpostoFinal;
    }
}
