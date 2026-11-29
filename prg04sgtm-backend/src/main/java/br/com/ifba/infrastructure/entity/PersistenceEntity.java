package br.com.ifba.infrastructure.entity;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.io.Serializable;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entidade base mapeada para todas as entidades do sistema.
 * Fornece o identificador único com geração automática.
 *
 * @author eduar
 */
@MappedSuperclass
@Data
@NoArgsConstructor
public abstract class PersistenceEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

}
