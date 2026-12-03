package com.ifbiblioteca.demo.notificacao;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    boolean existsByUsuarioIdAndTipoAndReferencia(UUID usuarioId, TipoNotificacao tipo, String referencia);

    Page<Notificacao> findByUsuarioId(UUID usuarioId, Pageable pageable);

    List<Notificacao> findByUsuarioIdAndTipo(UUID usuarioId, TipoNotificacao tipo);

    long countByUsuarioIdAndLidaEmIsNull(UUID usuarioId);
}
