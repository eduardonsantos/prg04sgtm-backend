package br.com.ifba.imovel.repository;

import br.com.ifba.imovel.entity.Imovel;
import jakarta.persistence.LockModeType;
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
 *
 * @author eduar
 */
@Repository
public interface ImovelRepository extends JpaRepository<Imovel, Long> {

    // Busca imóvel pela inscrição imobiliária 
    Optional<Imovel> findByInscricaoImobiliaria(String inscricaoImobiliaria);

    // Lista apenas imóveis ativos
    List<Imovel> findByAtivoTrue();

    // Lista apenas imóveis ativos de forma paginada
    Page<Imovel> findByAtivoTrue(Pageable pageable);

    // Lista todos os imóveis ativos de um contribuinte específico
    List<Imovel> findByContribuinteIdAndAtivoTrue(Long contribuinteId);

    boolean existsByContribuinteIdAndAtivoTrue(Long contribuinteId);

    /** Lock pessimista usado ao criar lançamentos para serializar duplicidade. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Imovel i where i.id = :id")
    Optional<Imovel> findByIdForUpdate(@Param("id") Long id);
}
