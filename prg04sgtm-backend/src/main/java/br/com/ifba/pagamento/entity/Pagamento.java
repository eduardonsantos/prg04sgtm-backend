package br.com.ifba.pagamento.entity;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.infrastructure.entity.PersistenceEntity;
import br.com.ifba.usuario.entity.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entidade que representa um Pagamento de boleto da prefeitura.
 *
 * @author eduar
 */
@Entity
@Table(name = "tb_pagamento")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Setter
public class Pagamento extends PersistenceEntity implements Serializable {

    @Column(nullable = false)
    private LocalDate dataPagamento;

    @Column(nullable = false)
    private Double valorPago;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Boolean ativo = true;

    @ManyToOne
    @JoinColumn(name = "boleto_id", nullable = false)
    private BoletosPrefeitura boletoPrefeitura;

    // Rel. 8 — lado filho: usuário operador que registrou o pagamento
    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    public Boolean processarBaixaManual(BoletosPrefeitura boleto, Usuario usuario) {
        this.boletoPrefeitura = boleto;
        this.usuario          = usuario;
        this.dataPagamento    = LocalDate.now();
        this.valorPago        = boleto.getValorBoleto();
        this.status           = "APROVADO";
        this.ativo            = true;

        boleto.quitar();
        return true;
    }

    /**
     * Transição de domínio rico: estorno do pagamento e reabertura do boleto.
     */
    public void estornar() {
        this.ativo = false;
        this.status = "ESTORNADO";
        if (this.boletoPrefeitura != null) {
            this.boletoPrefeitura.estornar();
        }
    }

    /**
     * Transição de domínio rico: inativação lógica.
     */
    public void inativar() {
        this.ativo = false;
    }
}
