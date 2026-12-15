package br.com.ifba.pagamento.repository;

import br.com.ifba.pagamento.entity.Pagamento;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * Repositório JPA para Pagamento.
 * Spring Data gera as implementações automaticamente a partir dos nomes dos métodos.
 *
 * @author Sistema de Tributos
 */
@Repository
public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    /** Retorna apenas os pagamentos não estornados (soft-delete). */
    List<Pagamento> findByAtivoTrue();

    /** Retorna apenas os pagamentos ativos de forma paginada. */
    Page<Pagamento> findByAtivoTrue(Pageable pageable);

    /** Retorna os pagamentos ativos e os estornados (histórico) de forma paginada. */
    Page<Pagamento> findByAtivoTrueOrStatus(String status, Pageable pageable);

    /** Retorna os pagamentos ativos registrados por um usuário específico. */
    List<Pagamento> findByUsuarioIdAndAtivoTrue(Long usuarioId);

    /** Retorna pagamentos filtrados por status ("APROVADO" ou "ESTORNADO"). */
    List<Pagamento> findByStatusAndAtivoTrue(String status);

    boolean existsByBoletoPrefeituraId(Long boletoId);
    
    boolean existsByBoletoPrefeituraIdAndAtivoTrue(Long boletoId);

    @Query("select coalesce(sum(p.valorPago), 0) from Pagamento p "
            + "where p.ativo = true and p.status = 'APROVADO'")
    BigDecimal somarTotalArrecadado();
}
