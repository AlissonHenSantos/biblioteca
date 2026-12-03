package com.ifbiblioteca.demo.acervo;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ifbiblioteca.demo.acervo.AcervoDtos.ExemplarDto;
import com.ifbiblioteca.demo.acervo.AcervoDtos.LivroFicha;
import com.ifbiblioteca.demo.acervo.AcervoDtos.LivroRequest;
import com.ifbiblioteca.demo.acervo.AcervoDtos.LivroResumo;
import com.ifbiblioteca.demo.comum.Pagina;
import com.ifbiblioteca.demo.usuario.UsuarioAtual;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/livros")
public class LivroController {

    private final LivroService service;
    private final ExemplarService exemplares;
    private final UsuarioAtual atual;

    public LivroController(LivroService service, ExemplarService exemplares, UsuarioAtual atual) {
        this.service = service;
        this.exemplares = exemplares;
        this.atual = atual;
    }

    @GetMapping
    public Pagina<LivroResumo> buscar(@RequestParam(required = false) String q,
            @RequestParam(required = false) String isbn, @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Boolean disponivel,
            @RequestParam(defaultValue = "false") boolean incluirInativos,
            @RequestParam(defaultValue = "titulo") String ordenar, @RequestParam(defaultValue = "asc") String direcao,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        var filtro = new LivroService.FiltroBusca(q, isbn, categoriaId, disponivel, incluirInativos && atual.isBalcao());
        return service.buscar(filtro, pagina, tamanho, ordenar, direcao);
    }

    @GetMapping("/{id}")
    public LivroFicha ficha(@PathVariable Long id) {
        return service.ficha(id, atual.isBalcao());
    }

    @GetMapping("/{id}/exemplares")
    public List<ExemplarDto> exemplares(@PathVariable Long id) {
        return exemplares.doLivro(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LivroFicha criar(@Valid @RequestBody LivroRequest r) {
        return service.criar(r, atual.id());
    }

    @PutMapping("/{id}")
    public LivroFicha atualizar(@PathVariable Long id, @Valid @RequestBody LivroRequest r) {
        return service.atualizar(id, r, atual.id());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inativar(@PathVariable Long id) {
        service.inativar(id, atual.id());
    }

    @PostMapping("/{id}/reativacao")
    public LivroFicha reativar(@PathVariable Long id) {
        return service.reativar(id, atual.id());
    }
}
