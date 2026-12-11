package br.com.ifba.boleto.repository;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repositório JPA para BoletosPrefeitura.
 *
 * @author Sistema de Tributos
 */
@Repository
public interface BoletosPrefeituraRepository extends JpaRepository<BoletosPrefeitura, Long> {

    /** Retorna todos os boletos não inativados (soft-delete). */
    List<BoletosPrefeitura> findByAtivoTrue();

    /** Retorna os boletos ativos de forma paginada. */
    Page<BoletosPrefeitura> findByAtivoTrue(Pageable pageable);

    /** Retorna todos os boletos gerados por um lançamento específico. */
    List<BoletosPrefeitura> findByLancamentoImpostoIdAndAtivoTrue(Long lancamentoId);

    /**
     * Retorna boletos filtrando por status e ativos.
     * Exemplo de uso: findByStatusAndAtivoTrue("PENDENTE")
     */
    List<BoletosPrefeitura> findByStatusAndAtivoTrue(String status);

    /**
     * Busca boleto pelo código de barras.
     * Usado para garantir unicidade antes de salvar.
     */
    Optional<BoletosPrefeitura> findByNumeroCodigoBarras(String codigoBarras);

    boolean existsByNumeroCodigoBarras(String codigoBarras);

    /**
     * Carrega o boleto com lock pessimista de escrita.
     * Serializa baixas/estornos concorrentes do mesmo boleto.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BoletosPrefeitura b where b.id = :id")
    Optional<BoletosPrefeitura> findByIdForUpdate(@Param("id") Long id);

    /**
     * Carrega com lock pessimista todos os boletos ativos de um lançamento.
     * A ordenação por id garante uma ordem de aquisição de locks consistente
     * entre transações concorrentes, evitando deadlock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BoletosPrefeitura b "
            + "where b.lancamentoImposto.id = :lancamentoId and b.ativo = true "
            + "order by b.id")
    List<BoletosPrefeitura> findByLancamentoImpostoIdAndAtivoTrueForUpdate(
            @Param("lancamentoId") Long lancamentoId);

    /** Quantidade de boletos em aberto (PENDENTE/VENCIDO) de um imóvel. */
    @Query("select count(b) from BoletosPrefeitura b "
            + "where b.lancamentoImposto.imovel.id = :imovelId and b.ativo = true "
            + "and b.status in ('PENDENTE', 'VENCIDO')")
    long countEmAbertoPorImovel(@Param("imovelId") Long imovelId);

    @Query("select coalesce(sum(b.valorBoleto), 0) from BoletosPrefeitura b "
            + "where b.ativo = true and b.status in ('PENDENTE', 'VENCIDO')")
    BigDecimal somarEmAberto();

    @Query("select coalesce(sum(b.valorBoleto), 0) from BoletosPrefeitura b "
            + "where b.ativo = true and b.status = 'VENCIDO'")
    BigDecimal somarVencido();

    @Query("select b.status, count(b) from BoletosPrefeitura b "
            + "where b.ativo = true group by b.status")
    List<Object[]> contarPorStatus();
}
