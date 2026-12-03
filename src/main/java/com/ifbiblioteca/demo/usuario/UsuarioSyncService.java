package com.ifbiblioteca.demo.usuario;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** RF01: cria/atualiza o espelho local a partir das claims do token. */
@Service
public class UsuarioSyncService {

    private final UsuarioRepository repo;
    private final TransactionTemplate tx;
    private final Clock clock;
    /** Evita ir ao banco a cada requisicao quando nada mudou. */
    private final Map<UUID, String> sincronizados = new ConcurrentHashMap<>();

    public UsuarioSyncService(UsuarioRepository repo, TransactionTemplate tx, Clock clock) {
        this.repo = repo;
        this.tx = tx;
        this.clock = clock;
    }

    public void sincronizar(UUID id, String nome, String cpf, Perfil perfil) {
        String digitos = cpf == null ? null : cpf.replaceAll("\\D", "");
        String impressao = nome + "|" + digitos + "|" + perfil;
        if (impressao.equals(sincronizados.get(id))) {
            return;
        }
        try {
            tx.executeWithoutResult(s -> upsert(id, nome, digitos, perfil));
        } catch (DataIntegrityViolationException corrida) {
            // outra requisicao do mesmo usuario inseriu primeiro: tenta como atualizacao
            tx.executeWithoutResult(s -> upsert(id, nome, digitos, perfil));
        }
        sincronizados.put(id, impressao);
    }

    private void upsert(UUID id, String nome, String cpf, Perfil perfil) {
        Instant agora = clock.instant();
        Usuario u = repo.findById(id).orElse(null);
        if (u == null) {
            u = new Usuario(id);
            u.setCriadoEm(agora);
        } else if (Objects.equals(u.getNome(), nome) && Objects.equals(u.getCpf(), cpf)
                && u.getPerfil() == perfil && u.isAtivo()) {
            return;
        }
        u.setNome(nome);
        u.setCpf(cpf);
        u.setPerfil(perfil);
        u.setAtivo(true);
        u.setAtualizadoEm(agora);
        repo.saveAndFlush(u);
    }

    /** Usado em testes para garantir nova sincronizacao. */
    public void limparCache() {
        sincronizados.clear();
    }
}
