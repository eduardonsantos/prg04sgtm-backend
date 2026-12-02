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

    @Column(nullable = false)
    private Double areaTerreno;

    @Column(nullable = false)
    private Double areaConstruida;

    @Column(name = "valor_venal", nullable = false)
    private Double valorVenal;

    @Column(nullable = false)
    private Boolean ativo = true;

    // Cada imóvel possui seu próprio endereço
    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "endereco_id", referencedColumnName = "id")
    private Endereco endereco;

    // Vários imóveis pertencem a um único Contribuinte
    @ManyToOne
    @JoinColumn(name = "contribuinte_id", nullable = false)
    private Contribuinte contribuinte;

    public Double calcularValorVenal() {
        double valorM2Terreno    = 500.0;
        double valorM2Construcao = 800.0;
        return (this.areaTerreno * valorM2Terreno) + (this.areaConstruida * valorM2Construcao);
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
