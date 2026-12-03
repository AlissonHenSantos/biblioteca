package com.ifbiblioteca.demo.auditoria;

import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ifbiblioteca.demo.comum.Pagina;

@RestController
@RequestMapping("/auditoria")
public class AuditoriaController {

    private final AuditoriaRepository repo;

    public AuditoriaController(AuditoriaRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Pagina<Auditoria> listar(@RequestParam(defaultValue = "") String acao,
            @RequestParam(defaultValue = "") String entidade,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        return Pagina.de(repo.filtrar(acao, entidade,
                Pagina.pageable(pagina, tamanho, Sort.by(Sort.Direction.DESC, "quando", "id"))), a -> a);
    }
}
