package com.ifbiblioteca.demo.politica;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ifbiblioteca.demo.usuario.Perfil;

public interface PoliticaRepository extends JpaRepository<Politica, Perfil> {
}
