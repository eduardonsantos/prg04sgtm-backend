package br.com.ifba.contribuinte.entity;

import br.com.ifba.endereco.entity.Endereco;
import br.com.ifba.imovel.entity.Imovel;
import br.com.ifba.infrastructure.entity.PersistenceEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entidade que representa um Contribuinte cadastrado na prefeitura.
 *
 * @author eduar
 */
@Entity
@Table(name = "tb_contribuinte")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Setter
public class Contribuinte extends PersistenceEntity implements Serializable {

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String cpfCnpj;

    @Column(nullable = false)
    private String telefone;

    @Column(nullable = false)
    private String email;

    @Column(name = "ativo", nullable = false)
    private Boolean ativo = true;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "endereco_id", referencedColumnName = "id")
    private Endereco endereco;

    @OneToMany(mappedBy = "contribuinte")
    private List<Imovel> imoveis = new ArrayList<>();

    /**
     * Transição de domínio rico: inativação lógica do contribuinte.
     */
    public void inativar() {
        this.ativo = false;
    }

    /**
     * Transição de domínio rico: reativação do contribuinte.
     */
    public void ativar() {
        this.ativo = true;
    }
}
