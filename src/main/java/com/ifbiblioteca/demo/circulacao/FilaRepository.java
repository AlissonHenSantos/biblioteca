package com.ifbiblioteca.demo.circulacao;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FilaRepository extends JpaRepository<FilaEspera, Long> {

    Optional<FilaEspera> findFirstByUsuarioIdAndLivroIdAndSituacao(UUID usuarioId, Long livroId, SituacaoFila s);

    List<FilaEspera> findByLivroIdAndSituacaoOrderByIdAsc(Long livroId, SituacaoFila situacao);

    long countByLivroIdAndSituacao(Long livroId, SituacaoFila situacao);

    long countBySituacao(SituacaoFila situacao);

    long countByLivroIdAndSituacaoAndIdLessThan(Long livroId, SituacaoFila situacao, Long id);

    @Query("""
            select f from FilaEspera f join fetch f.livro
            where f.usuario.id = :usuarioId and f.situacao = :situacao order by f.id
            """)
    List<FilaEspera> doUsuario(@Param("usuarioId") UUID usuarioId, @Param("situacao") SituacaoFila situacao);
}
