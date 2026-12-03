package com.ifbiblioteca.demo.acervo;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ifbiblioteca.demo.acervo.AcervoDtos.ExemplarDto;
import com.ifbiblioteca.demo.acervo.AcervoDtos.ExemplarRequest;
import com.ifbiblioteca.demo.acervo.AcervoDtos.ExemplarUpdate;
import com.ifbiblioteca.demo.acervo.AcervoDtos.HistoricoDto;
import com.ifbiblioteca.demo.acervo.AcervoDtos.SituacaoRequest;
import com.ifbiblioteca.demo.circulacao.CirculacaoService;
import com.ifbiblioteca.demo.usuario.UsuarioAtual;

import jakarta.validation.Valid;

/** RF04/RF05 (balcao). */
@RestController
@RequestMapping("/exemplares")
public class ExemplarController {

    private final ExemplarService service;
    private final CirculacaoService circulacao;
    private final UsuarioAtual atual;

    public ExemplarController(ExemplarService service, CirculacaoService circulacao, UsuarioAtual atual) {
        this.service = service;
        this.circulacao = circulacao;
        this.atual = atual;
    }

    @GetMapping
    public ExemplarDto porTombo(@RequestParam String tombo) {
        return service.porTombo(tombo);
    }

    @GetMapping("/{id}")
    public ExemplarDto obter(@PathVariable Long id) {
        return service.porId(id);
    }

    @GetMapping("/{id}/historico")
    public List<HistoricoDto> historico(@PathVariable Long id) {
        return service.historico(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExemplarDto criar(@Valid @RequestBody ExemplarRequest r) {
        return service.criar(r, atual.id());
    }

    @PutMapping("/{id}")
    public ExemplarDto atualizar(@PathVariable Long id, @Valid @RequestBody ExemplarUpdate r) {
        return service.atualizar(id, r, atual.id());
    }

    @PatchMapping("/{id}/situacao")
    public ExemplarDto alterarSituacao(@PathVariable Long id, @Valid @RequestBody SituacaoRequest r) {
        return circulacao.alterarSituacao(id, r.situacao(), r.motivo(), atual.id());
    }

    @DeleteMapping("/{id}")
    public ExemplarDto baixar(@PathVariable Long id) {
        return circulacao.baixar(id, atual.id());
    }
}
