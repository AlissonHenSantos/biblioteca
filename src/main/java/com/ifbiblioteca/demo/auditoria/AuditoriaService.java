package com.ifbiblioteca.demo.auditoria;

import java.time.Clock;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** RF28: quem, quando, o que. Detalhes nunca levam CPF (RNF12). */
@Service
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

    private final AuditoriaRepository repo;
    private final Clock clock;

    public AuditoriaService(AuditoriaRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(UUID ator, String acao, String entidade, Object entidadeId, String detalhe) {
        String det = detalhe != null && detalhe.length() > 1000 ? detalhe.substring(0, 1000) : detalhe;
        repo.save(new Auditoria(ator, acao, entidade, entidadeId == null ? null : entidadeId.toString(), det,
                clock.instant()));
        log.info("auditoria acao={} entidade={} id={} ator={}", acao, entidade, entidadeId, ator);
    }
}
