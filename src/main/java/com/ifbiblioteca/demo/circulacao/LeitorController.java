package com.ifbiblioteca.demo.circulacao;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.EmprestimoDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.FilaDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.MeusEmprestimos;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.SolicitacaoDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.SolicitacaoRequest;
import com.ifbiblioteca.demo.usuario.UsuarioAtual;

import jakarta.validation.Valid;

/** Acoes do leitor (qualquer perfil autenticado). */
@RestController
public class LeitorController {

    private final CirculacaoService circulacao;
    private final ConsultaService consultas;
    private final UsuarioAtual atual;

    public LeitorController(CirculacaoService circulacao, ConsultaService consultas, UsuarioAtual atual) {
        this.circulacao = circulacao;
        this.consultas = consultas;
        this.atual = atual;
    }

    @PostMapping("/solicitacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public SolicitacaoDto solicitar(@Valid @RequestBody SolicitacaoRequest r) {
        return circulacao.solicitar(atual.id(), r.livroId(), r.retiradaAte());
    }

    @DeleteMapping("/solicitacoes/{id}")
    public SolicitacaoDto cancelar(@PathVariable Long id) {
        return circulacao.cancelar(id, atual.id(), atual.isBalcao());
    }

    @PostMapping("/livros/{id}/fila")
    @ResponseStatus(HttpStatus.CREATED)
    public FilaDto entrarNaFila(@PathVariable Long id) {
        return circulacao.entrarNaFila(atual.id(), id);
    }

    @DeleteMapping("/livros/{id}/fila")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sairDaFila(@PathVariable Long id) {
        circulacao.sairDaFila(atual.id(), id);
    }

    @GetMapping("/meus/emprestimos")
    public MeusEmprestimos meus(@RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        return consultas.meus(atual.id(), pagina, tamanho);
    }

    @PostMapping("/emprestimos/{id}/renovacao")
    public EmprestimoDto renovar(@PathVariable Long id) {
        return circulacao.renovar(id, atual.id());
    }
}
