package com.ifbiblioteca.demo.circulacao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ifbiblioteca.demo.politica.TipoPenalidade;

import jakarta.persistence.LockModeType;

public interface PenalidadeRepository extends JpaRepository<Penalidade, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Penalidade p where p.id = :id")
    Optional<Penalidade> findComTrava(@Param("id") Long id);

    boolean existsByUsuarioIdAndTipoAndSituacao(UUID usuarioId, TipoPenalidade tipo, SituacaoPenalidade situacao);

    @Query("""
            select max(p.suspensaoAte) from Penalidade p
            where p.usuario.id = :usuarioId
              and p.tipo = com.ifbiblioteca.demo.politica.TipoPenalidade.SUSPENSAO
              and p.situacao = com.ifbiblioteca.demo.circulacao.SituacaoPenalidade.PENDENTE
              and p.suspensaoAte > :agora
            """)
    Instant suspensaoVigenteAte(@Param("usuarioId") UUID usuarioId, @Param("agora") Instant agora);

    List<Penalidade> findByUsuarioIdAndSituacaoOrderByCriadaEmDesc(UUID usuarioId, SituacaoPenalidade situacao);

    long countBySituacao(SituacaoPenalidade situacao);
}
