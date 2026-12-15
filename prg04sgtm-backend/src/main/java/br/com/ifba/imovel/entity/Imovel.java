package br.com.ifba.imovel.entity;

import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.endereco.entity.Endereco;
import br.com.ifba.infrastructure.entity.PersistenceEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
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
 * Entidade que representa um Imóvel cadastrado na prefeitura.
 *
 * @author eduardo
 */
@Entity
@Table(name = "tb_imovel")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Setter
public class Imovel extends PersistenceEntity implements Serializable {

    @Column(nullable = false, unique = true)
    private String inscricaoImobiliaria;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal areaTerreno;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal areaConstruida;

    @Column(name = "valor_venal", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorVenal;

    @Column(nullable = false)
    private Boolean ativo = true;

    @Column(nullable = true)
    private Double latitude;

    @Column(nullable = true)
    private Double longitude;

    // Cada imóvel possui seu próprio endereço
    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "endereco_id", referencedColumnName = "id")
    private Endereco endereco;

    // Vários imóveis pertencem a um único Contribuinte
    @ManyToOne
    @JoinColumn(name = "contribuinte_id", nullable = false)
    private Contribuinte contribuinte;

    /**
     * Calcula o valor venal pela metragem. Os valores do metro quadrado são
     * parametrizados em application.properties (iptu.valor-m2-terreno e
     * iptu.valor-m2-construcao) e repassados pelo service que orquestra o cálculo.
     */
    public BigDecimal calcularValorVenal(final BigDecimal valorM2Terreno,
            final BigDecimal valorM2Construcao) {
        BigDecimal areaTerreno = this.areaTerreno == null ? BigDecimal.ZERO : this.areaTerreno;
        BigDecimal areaConstruida = this.areaConstruida == null ? BigDecimal.ZERO : this.areaConstruida;
        BigDecimal valorTerreno = areaTerreno.multiply(valorM2Terreno);
        BigDecimal valorConstrucao = areaConstruida.multiply(valorM2Construcao);
        return valorTerreno.add(valorConstrucao).setScale(2, RoundingMode.HALF_EVEN);
    }

    /**
     * Transição de domínio rico: inativação lógica do imóvel.
     */
    public void inativar() {
        this.ativo = false;
    }

    /**
     * Transição de domínio rico: reativação do imóvel.
     */
    public void ativar() {
        this.ativo = true;
    }
}
