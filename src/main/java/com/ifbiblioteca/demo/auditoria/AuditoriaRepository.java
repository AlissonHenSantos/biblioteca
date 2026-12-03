package com.ifbiblioteca.demo.auditoria;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    @Query("""
            select a from Auditoria a
            where (:acao = '' or a.acao = :acao) and (:entidade = '' or a.entidade = :entidade)
            """)
    Page<Auditoria> filtrar(@Param("acao") String acao, @Param("entidade") String entidade, Pageable pageable);
}
