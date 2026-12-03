package com.ifbiblioteca.demo.circulacao;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface SolicitacaoRepository extends JpaRepository<Solicitacao, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Solicitacao s where s.id = :id")
    Optional<Solicitacao> findComTrava(@Param("id") Long id);

    Optional<Solicitacao> findFirstByExemplarIdAndSituacao(Long exemplarId, SituacaoSolicitacao situacao);

    long countByUsuarioIdAndSituacao(UUID usuarioId, SituacaoSolicitacao situacao);

    long countBySituacao(SituacaoSolicitacao situacao);

    boolean existsByUsuarioIdAndLivroIdAndSituacao(UUID usuarioId, Long livroId, SituacaoSolicitacao situacao);

    @Query("""
            select s from Solicitacao s join fetch s.livro join fetch s.exemplar
            where s.usuario.id = :usuarioId and s.situacao = :situacao order by s.expiraEm
            """)
    List<Solicitacao> doUsuario(@Param("usuarioId") UUID usuarioId, @Param("situacao") SituacaoSolicitacao situacao);

    @Query("""
            select s.id from Solicitacao s
            where s.situacao = com.ifbiblioteca.demo.circulacao.SituacaoSolicitacao.PRONTA and s.expiraEm < :agora
            order by s.id
            """)
    List<Long> idsVencidas(@Param("agora") Instant agora);

    @Query("""
            select count(s) from Solicitacao s
            where s.situacao = com.ifbiblioteca.demo.circulacao.SituacaoSolicitacao.PRONTA and s.expiraEm < :limite
            """)
    long prontasExpirandoAntes(@Param("limite") Instant limite);

    @Query(value = """
            select s from Solicitacao s join fetch s.usuario u join fetch s.livro join fetch s.exemplar
            where s.situacao in :situacoes
              and (:busca = '' or lower(u.nome) like lower(concat('%', :busca, '%'))
                   or (:cpf <> '' and u.cpf like concat(:cpf, '%')))
            """, countQuery = """
            select count(s) from Solicitacao s join s.usuario u
            where s.situacao in :situacoes
              and (:busca = '' or lower(u.nome) like lower(concat('%', :busca, '%'))
                   or (:cpf <> '' and u.cpf like concat(:cpf, '%')))
            """)
    Page<Solicitacao> buscar(@Param("situacoes") Collection<SituacaoSolicitacao> situacoes,
            @Param("busca") String busca, @Param("cpf") String cpf, Pageable pageable);
}
