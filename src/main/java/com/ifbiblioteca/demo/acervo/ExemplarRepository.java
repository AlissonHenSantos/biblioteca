package com.ifbiblioteca.demo.acervo;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface ExemplarRepository extends JpaRepository<Exemplar, Long> {

    boolean existsByTombo(String tombo);

    Optional<Exemplar> findByTombo(String tombo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Exemplar e where e.tombo = :tombo")
    Optional<Exemplar> findComTravaPorTombo(@Param("tombo") String tombo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Exemplar e where e.id = :id")
    Optional<Exemplar> findComTrava(@Param("id") Long id);

    List<Exemplar> findByLivroIdOrderByTombo(Long livroId);

    @Query("""
            select e.id from Exemplar e
            where e.livro.id = :livroId and e.ativo = true
              and e.situacao = com.ifbiblioteca.demo.acervo.SituacaoExemplar.DISPONIVEL
            order by e.id
            """)
    List<Long> idsDisponiveis(@Param("livroId") Long livroId);

    /** Troca atomica de situacao: so um de dois pedidos simultaneos consegue (RNF09). */
    @Modifying(flushAutomatically = true)
    @Query("update Exemplar e set e.situacao = :nova where e.id = :id and e.situacao = :atual and e.ativo = true")
    int trocarSituacao(@Param("id") Long id, @Param("atual") SituacaoExemplar atual,
            @Param("nova") SituacaoExemplar nova);

    @Query("""
            select e.livro.id, e.situacao, count(e) from Exemplar e
            where e.livro.id in :ids and e.ativo = true group by e.livro.id, e.situacao
            """)
    List<Object[]> contarPorSituacao(@Param("ids") Collection<Long> ids);

    @Query("""
            select count(e) > 0 from Exemplar e where e.livro.id = :livroId and e.ativo = true
              and e.situacao in (com.ifbiblioteca.demo.acervo.SituacaoExemplar.EMPRESTADO,
                                 com.ifbiblioteca.demo.acervo.SituacaoExemplar.RESERVADO)
            """)
    boolean livroTemCirculacao(@Param("livroId") Long livroId);
}
