package com.ifbiblioteca.demo.acervo;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ifbiblioteca.demo.acervo.AcervoDtos.CategoriaDto;
import com.ifbiblioteca.demo.acervo.AcervoDtos.CategoriaRequest;
import com.ifbiblioteca.demo.auditoria.AuditoriaService;
import com.ifbiblioteca.demo.comum.ApiException;
import com.ifbiblioteca.demo.usuario.UsuarioAtual;

import jakarta.validation.Valid;

/** RF06. */
@RestController
@RequestMapping("/categorias")
public class CategoriaController {

    private final CategoriaRepository repo;
    private final LivroRepository livros;
    private final AuditoriaService auditoria;
    private final UsuarioAtual atual;

    public CategoriaController(CategoriaRepository repo, LivroRepository livros, AuditoriaService auditoria,
            UsuarioAtual atual) {
        this.repo = repo;
        this.livros = livros;
        this.auditoria = auditoria;
        this.atual = atual;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<CategoriaDto> listar() {
        return repo.findAll(Sort.by("nome")).stream().map(CategoriaDto::de).toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public CategoriaDto obter(@PathVariable Long id) {
        return repo.findById(id).map(CategoriaDto::de)
                .orElseThrow(() -> ApiException.naoEncontrado("Categoria não encontrada."));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CategoriaDto criar(@Valid @RequestBody CategoriaRequest r) {
        String nome = r.nome().trim();
        if (repo.findByNomeIgnoreCase(nome).isPresent()) {
            throw ApiException.conflito("Já existe categoria com esse nome.");
        }
        Categoria c = new Categoria();
        c.setNome(nome);
        c.setDescricao(r.descricao());
        repo.save(c);
        auditoria.registrar(atual.id(), "CATEGORIA_CRIADA", "categoria", c.getId(), nome);
        return CategoriaDto.de(c);
    }

    @PutMapping("/{id}")
    @Transactional
    public CategoriaDto atualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest r) {
        Categoria c = repo.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Categoria não encontrada."));
        String nome = r.nome().trim();
        repo.findByNomeIgnoreCase(nome).filter(o -> !o.getId().equals(id)).ifPresent(o -> {
            throw ApiException.conflito("Já existe categoria com esse nome.");
        });
        c.setNome(nome);
        c.setDescricao(r.descricao());
        auditoria.registrar(atual.id(), "CATEGORIA_EDITADA", "categoria", id, nome);
        return CategoriaDto.de(c);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void excluir(@PathVariable Long id) {
        Categoria c = repo.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Categoria não encontrada."));
        if (livros.existsByCategoriaId(id)) {
            throw ApiException.conflito("Há livros nesta categoria; mova-os antes de excluir.");
        }
        repo.delete(c);
        auditoria.registrar(atual.id(), "CATEGORIA_EXCLUIDA", "categoria", id, c.getNome());
    }
}
