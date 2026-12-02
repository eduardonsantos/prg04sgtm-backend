package br.com.ifba.usuario.entity;

import br.com.ifba.infrastructure.entity.PersistenceEntity;
import br.com.ifba.pagamento.entity.Pagamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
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
 * Entidade que representa um Usuário do sistema de tributos municipais.
 *
 * @author eduardo
 */
@Entity
@Table(name = "tb_usuario")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Setter
public class Usuario extends PersistenceEntity implements Serializable {

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String login;

    @Column(nullable = false)
    private String senha;

    @Column(name = "nivel_acesso", nullable = false)
    private String nivelAcesso;

    @Column(name = "ativo", nullable = false, columnDefinition = "boolean default true")
    private Boolean ativo = true;

    @OneToMany(mappedBy = "usuario")
    private List<Pagamento> pagamentos = new ArrayList<>();

    /**
     * Transição de domínio rico: inativação lógica da conta de usuário.
     */
    public void inativar() {
        this.ativo = false;
    }

    /**
     * Transição de domínio rico: reativação da conta de usuário.
     */
    public void ativar() {
        this.ativo = true;
    }
}
