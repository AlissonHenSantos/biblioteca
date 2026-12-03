package com.ifbiblioteca.demo.politica;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifbiblioteca.demo.usuario.Perfil;
import com.ifbiblioteca.demo.usuario.UsuarioAtual;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/politicas")
@Validated
public class PoliticaController {

    private final PoliticaService service;
    private final UsuarioAtual atual;

    public PoliticaController(PoliticaService service, UsuarioAtual atual) {
        this.service = service;
        this.atual = atual;
    }

    @GetMapping
    public List<Politica> listar() {
        return service.listar();
    }

    @PutMapping("/{perfil}")
    public Politica atualizar(@PathVariable Perfil perfil, @Valid @RequestBody PoliticaService.PoliticaRequest r) {
        return service.atualizar(perfil, r, atual.id());
    }
}
