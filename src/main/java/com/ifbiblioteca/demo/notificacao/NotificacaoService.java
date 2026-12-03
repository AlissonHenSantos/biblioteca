package com.ifbiblioteca.demo.notificacao;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * RF24. Canal atual: notificacoes dentro do sistema (GET /meus/notificacoes). O envio por e-mail/push
 * depende de decisao pendente (secao 10) e pode ser plugado aqui.
 */
@Service
public class NotificacaoService {

    private final NotificacaoRepository repo;
    private final Clock clock;

    public NotificacaoService(NotificacaoRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    /** Idempotente por (usuario, tipo, referencia): jobs podem rodar de novo sem duplicar avisos. */
    @Transactional
    public boolean notificar(UUID usuarioId, TipoNotificacao tipo, String referencia, String mensagem) {
        if (repo.existsByUsuarioIdAndTipoAndReferencia(usuarioId, tipo, referencia)) {
            return false;
        }
        String msg = mensagem.length() > 500 ? mensagem.substring(0, 500) : mensagem;
        repo.save(new Notificacao(usuarioId, tipo, msg, referencia, clock.instant()));
        return true;
    }
}
