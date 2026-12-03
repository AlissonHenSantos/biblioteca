package com.ifbiblioteca.demo.circulacao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Rotinas agendadas (RNF10). Rodam numa unica instancia (Render Free) com fixedDelay, entao nao se sobrepoem;
 * cada transicao e idempotente (trava + recheck de estado, notificacao unica por referencia), o que torna seguro
 * reexecutar apos reinicio.
 */
@Component
@ConditionalOnProperty(name = "biblioteca.jobs.habilitados", havingValue = "true", matchIfMissing = true)
public class CirculacaoJobs {

    private static final Logger log = LoggerFactory.getLogger(CirculacaoJobs.class);

    private final CirculacaoService circulacao;
    private final AvisoService avisos;

    public CirculacaoJobs(CirculacaoService circulacao, AvisoService avisos) {
        this.circulacao = circulacao;
        this.avisos = avisos;
    }

    @Scheduled(fixedDelayString = "${biblioteca.jobs.expiracao-ms:60000}", initialDelay = 20000)
    public void expirarReservas() {
        try {
            circulacao.expirarReservasVencidas();
        } catch (RuntimeException e) {
            log.error("Falha no job de expiração de reservas", e);
        }
    }

    @Scheduled(fixedDelayString = "${biblioteca.jobs.avisos-ms:1800000}", initialDelay = 60000)
    public void enviarAvisos() {
        try {
            avisos.gerarAvisos();
        } catch (RuntimeException e) {
            log.error("Falha no job de avisos", e);
        }
    }
}
