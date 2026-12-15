package br.com.ifba.lancamento.repository;

import br.com.ifba.lancamento.entity.LancamentoImposto;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
     * Verifica duplicidade: mesmo imóvel + mesmo imposto + mesmo ano,
     * considerando apenas lançamentos ativos (soft delete permite relançar).
     */
    boolean existsByImovelIdAndImpostoIdAndAnoAndAtivoTrue(Long imovelId, Long impostoId, Integer ano);

    boolean existsByImovelIdAndAtivoTrue(Long imovelId);

    boolean existsByImovelIdAndAnoAndAtivoTrue(Long imovelId, Integer ano);

    boolean existsByImpostoIdAndAtivoTrue(Long impostoId);

    /**
     * Duplicidade de IPTU ativo para o mesmo imóvel e ano, independentemente
     * do imposto utilizado.
     */
    @Query("select count(l) from LancamentoImposto l "
            + "where l.imovel.id = :imovelId and l.ano = :ano and l.ativo = true "
            + "and type(l.imposto) = ImpostoIPTU")
    long countIptuAtivoPorImovelEAno(
            @Param("imovelId") Long imovelId,
            @Param("ano") Integer ano);

    /**
     * Mesma regra de duplicidade de IPTU, ignorando o próprio lançamento (usado
     * na edição de um lançamento existente).
     */
    @Query("select count(l) from LancamentoImposto l "
            + "where l.imovel.id = :imovelId and l.ano = :ano and l.ativo = true "
            + "and type(l.imposto) = ImpostoIPTU and l.id <> :lancamentoId")
    long countOutroIptuAtivoPorImovelEAno(
            @Param("imovelId") Long imovelId,
            @Param("ano") Integer ano,
            @Param("lancamentoId") Long lancamentoId);

    @Query(
            "select coalesce(sum(l.valorTotalCalculado), 0) from LancamentoImposto l "
            + "where l.ativo = true")
    BigDecimal somarTotalLancado();
}
