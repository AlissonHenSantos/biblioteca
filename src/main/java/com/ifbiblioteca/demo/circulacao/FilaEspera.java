package com.ifbiblioteca.demo.circulacao;

import java.time.Instant;

import com.ifbiblioteca.demo.acervo.Livro;
import com.ifbiblioteca.demo.usuario.Usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "fila_espera")
public class FilaEspera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livro_id")
    private Livro livro;
    @Enumerated(EnumType.STRING)
    private SituacaoFila situacao;
    @Column(name = "entrada_em")
    private Instant entradaEm;
    @Column(name = "encerrada_em")
    private Instant encerradaEm;

    protected FilaEspera() {
    }

    public FilaEspera(Usuario usuario, Livro livro, Instant entradaEm) {
        this.usuario = usuario;
        this.livro = livro;
        this.entradaEm = entradaEm;
        this.situacao = SituacaoFila.AGUARDANDO;
    }

    public void encerrar(SituacaoFila nova, Instant quando) {
        this.situacao = nova;
        this.encerradaEm = quando;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Livro getLivro() { return livro; }
    public SituacaoFila getSituacao() { return situacao; }
    public Instant getEntradaEm() { return entradaEm; }
    public Instant getEncerradaEm() { return encerradaEm; }
}
