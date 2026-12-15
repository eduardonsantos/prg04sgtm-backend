package br.com.ifba.lancamento.repository;

import br.com.ifba.lancamento.entity.LancamentoImposto;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * Repositório JPA para LancamentoImposto.
 * Spring Data gera as implementações automaticamente a partir dos nomes dos métodos.
 *
 * @author Sistema de Tributos
 */
@Repository
public interface LancamentoImpostoRepository extends JpaRepository<LancamentoImposto, Long> {

    /** Retorna apenas os lançamentos não inativados (soft-delete). */
    List<LancamentoImposto> findByAtivoTrue();

    /** Retorna apenas os lançamentos ativos de forma paginada. */
    Page<LancamentoImposto> findByAtivoTrue(Pageable pageable);

    /** Retorna os lançamentos ativos de um imóvel específico. */
    List<LancamentoImposto> findByImovelIdAndAtivoTrue(Long imovelId);

    /** Retorna os lançamentos ativos de um tipo de imposto específico. */
    List<LancamentoImposto> findByImpostoIdAndAtivoTrue(Long impostoId);

    /**
     * Verifica duplicidade: mesmo imóvel + mesmo imposto, considerando apenas
     * lançamentos ativos. Impostos distintos podem ser lançados no mesmo imóvel.
     */
    boolean existsByImovelIdAndImpostoIdAndAtivoTrue(Long imovelId, Long impostoId);

    /** Mesma regra na edição, ignorando o próprio lançamento. */
    boolean existsByImovelIdAndImpostoIdAndAtivoTrueAndIdNot(
            Long imovelId, Long impostoId, Long lancamentoId);

    boolean existsByImovelIdAndAtivoTrue(Long imovelId);

    boolean existsByImovelIdAndAnoAndAtivoTrue(Long imovelId, Integer ano);

    boolean existsByImpostoIdAndAtivoTrue(Long impostoId);

    @Query(
            "select coalesce(sum(l.valorTotalCalculado), 0) from LancamentoImposto l "
            + "where l.ativo = true")
    BigDecimal somarTotalLancado();
}
