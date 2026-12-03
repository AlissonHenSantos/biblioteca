package com.ifbiblioteca.demo.notificacao;

import java.time.Clock;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ifbiblioteca.demo.comum.ApiException;
import com.ifbiblioteca.demo.comum.Pagina;
import com.ifbiblioteca.demo.usuario.UsuarioAtual;

@RestController
@RequestMapping("/meus/notificacoes")
public class MinhasNotificacoesController {

    private final NotificacaoRepository repo;
    private final UsuarioAtual atual;
    private final Clock clock;

    public MinhasNotificacoesController(NotificacaoRepository repo, UsuarioAtual atual, Clock clock) {
        this.repo = repo;
        this.atual = atual;
        this.clock = clock;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Map<String, Object> listar(@RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        var id = atual.id();
        var page = repo.findByUsuarioId(id, Pagina.pageable(pagina, tamanho, Sort.by(Sort.Direction.DESC, "criadaEm", "id")));
        return Map.of("naoLidas", repo.countByUsuarioIdAndLidaEmIsNull(id), "notificacoes", Pagina.de(page, n -> n));
    }

    @PatchMapping("/{id}/lida")
    @Transactional
    public Notificacao marcarLida(@PathVariable Long id) {
        Notificacao n = repo.findById(id).filter(x -> x.getUsuarioId().equals(atual.id()))
                .orElseThrow(() -> ApiException.naoEncontrado("Notificação não encontrada."));
        if (n.getLidaEm() == null) {
            n.setLidaEm(clock.instant());
        }
        return n;
    }
}
