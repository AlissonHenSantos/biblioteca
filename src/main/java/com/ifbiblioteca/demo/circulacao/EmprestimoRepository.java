package com.ifbiblioteca.demo.circulacao;

import java.time.Instant;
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

public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Emprestimo e where e.id = :id")
    Optional<Emprestimo> findComTrava(@Param("id") Long id);

    Optional<Emprestimo> findFirstByExemplarIdAndDevolvidoEmIsNull(Long exemplarId);

    long countByUsuarioIdAndDevolvidoEmIsNull(UUID usuarioId);

    long countByDevolvidoEmIsNull();

    boolean existsByUsuarioIdAndDevolvidoEmIsNullAndVencimentoBefore(UUID usuarioId, Instant agora);

    @Query("""
            select count(e) > 0 from Emprestimo e
            where e.usuario.id = :usuarioId and e.exemplar.livro.id = :livroId and e.devolvidoEm is null
            """)
    boolean existsAtivoDoLivro(@Param("usuarioId") UUID usuarioId, @Param("livroId") Long livroId);

    @Query("select min(e.vencimento) from Emprestimo e where e.exemplar.livro.id = :livroId and e.devolvidoEm is null")
    Instant proximaDevolucao(@Param("livroId") Long livroId);

    @Query("""
            select e from Emprestimo e join fetch e.exemplar x join fetch x.livro
            where e.usuario.id = :usuarioId and e.devolvidoEm is null order by e.vencimento
            """)
    List<Emprestimo> ativosDoUsuario(@Param("usuarioId") UUID usuarioId);

    @Query(value = """
            select e from Emprestimo e join fetch e.exemplar x join fetch x.livro
            where e.usuario.id = :usuarioId and e.devolvidoEm is not null
            """, countQuery = "select count(e) from Emprestimo e where e.usuario.id = :usuarioId and e.devolvidoEm is not null")
    Page<Emprestimo> historicoDoUsuario(@Param("usuarioId") UUID usuarioId, Pageable pageable);

    @Query(value = """
            select e from Emprestimo e join fetch e.usuario u join fetch e.exemplar x join fetch x.livro
            where (:ativos = false or e.devolvidoEm is null)
              and (:devolvidos = false or e.devolvidoEm is not null)
              and e.vencimento < :vencimentoAntes
              and (:busca = '' or lower(u.nome) like lower(concat('%', :busca, '%'))
                   or (:cpf <> '' and u.cpf like concat(:cpf, '%')))
            """, countQuery = """
            select count(e) from Emprestimo e join e.usuario u
            where (:ativos = false or e.devolvidoEm is null)
              and (:devolvidos = false or e.devolvidoEm is not null)
              and e.vencimento < :vencimentoAntes
              and (:busca = '' or lower(u.nome) like lower(concat('%', :busca, '%'))
                   or (:cpf <> '' and u.cpf like concat(:cpf, '%')))
            """)
    Page<Emprestimo> buscar(@Param("ativos") boolean ativos, @Param("devolvidos") boolean devolvidos,
            @Param("vencimentoAntes") Instant vencimentoAntes, @Param("busca") String busca,
            @Param("cpf") String cpf, Pageable pageable);

    @Query("""
            select e from Emprestimo e join fetch e.exemplar x join fetch x.livro
            where e.devolvidoEm is null and e.vencimento >= :de and e.vencimento < :ate
            """)
    List<Emprestimo> ativosVencendoEntre(@Param("de") Instant de, @Param("ate") Instant ate);

    @Query("""
            select e from Emprestimo e join fetch e.exemplar x join fetch x.livro
            where e.devolvidoEm is null and e.vencimento < :agora
            """)
    List<Emprestimo> ativosVencidos(@Param("agora") Instant agora);

    @Query("select count(e) from Emprestimo e where e.devolvidoEm is null and e.vencimento < :agora")
    long contarAtrasados(@Param("agora") Instant agora);

    @Query("select count(e) from Emprestimo e where e.devolvidoEm is null and e.vencimento >= :de and e.vencimento < :ate")
    long contarAtivosVencendoEntre(@Param("de") Instant de, @Param("ate") Instant ate);

    @Query("select count(e) from Emprestimo e where e.devolvidoEm >= :de and e.devolvidoEm < :ate")
    long contarDevolvidosEntre(@Param("de") Instant de, @Param("ate") Instant ate);

    @Query("select count(e) from Emprestimo e where e.retiradaEm >= :de and e.retiradaEm < :ate")
    long contarRetiradosEntre(@Param("de") Instant de, @Param("ate") Instant ate);

    @Query("""
            select x.livro.id, x.livro.titulo, x.livro.autores, count(e) from Emprestimo e join e.exemplar x
            where e.retiradaEm >= :de and e.retiradaEm < :ate
            group by x.livro.id, x.livro.titulo, x.livro.autores order by count(e) desc
            """)
    List<Object[]> maisEmprestados(@Param("de") Instant de, @Param("ate") Instant ate, Pageable pageable);

    @Query("""
            select e from Emprestimo e join fetch e.usuario join fetch e.exemplar x join fetch x.livro
            where e.vencimento >= :de and e.vencimento < :ate
              and ((e.devolvidoEm is null and e.vencimento < :agora) or e.devolvidoEm > e.vencimento)
            order by e.vencimento
            """)
    List<Emprestimo> atrasosNoPeriodo(@Param("de") Instant de, @Param("ate") Instant ate, @Param("agora") Instant agora);
}
