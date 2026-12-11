package br.com.ifba.contribuinte.repository;

import br.com.ifba.contribuinte.entity.Contribuinte;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 *
 * @author eduar
 */
@Repository
public interface ContribuinteRepository extends JpaRepository<Contribuinte, Long> {

    Optional<Contribuinte> findByCpfCnpj(String cpfCnpj);

    Optional<Contribuinte> findByCpfCnpjAndAtivoTrue(String cpfCnpj);

    boolean existsByCpfCnpjAndAtivoTrue(String cpfCnpj);

    List<Contribuinte> findByAtivoTrue();

    Page<Contribuinte> findByAtivoTrue(Pageable pageable);
}
