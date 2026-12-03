package com.ifbiblioteca.demo.circulacao;

import java.time.Instant;
import java.util.UUID;

import com.ifbiblioteca.demo.acervo.Exemplar;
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
@Table(name = "solicitacao")
public class Solicitacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livro_id")
    private Livro livro;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exemplar_id")
    private Exemplar exemplar;
    @Enumerated(EnumType.STRING)
    private OrigemSolicitacao origem;
    @Enumerated(EnumType.STRING)
    private SituacaoSolicitacao situacao;
    @Column(name = "criada_em")
    private Instant criadaEm;
    @Column(name = "expira_em")
    private Instant expiraEm;
    @Column(name = "encerrada_em")
    private Instant encerradaEm;
    @Column(name = "encerrada_por")
    private UUID encerradaPor;

    protected Solicitacao() {
    }

    public Solicitacao(Usuario usuario, Livro livro, Exemplar exemplar, OrigemSolicitacao origem, Instant criadaEm,
            Instant expiraEm) {
        this.usuario = usuario;
        this.livro = livro;
        this.exemplar = exemplar;
        this.origem = origem;
        this.situacao = SituacaoSolicitacao.PRONTA;
        this.criadaEm = criadaEm;
        this.expiraEm = expiraEm;
    }

    public void encerrar(SituacaoSolicitacao nova, Instant quando, UUID por) {
        this.situacao = nova;
        this.encerradaEm = quando;
        this.encerradaPor = por;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Livro getLivro() { return livro; }
    public Exemplar getExemplar() { return exemplar; }
    public OrigemSolicitacao getOrigem() { return origem; }
    public SituacaoSolicitacao getSituacao() { return situacao; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getExpiraEm() { return expiraEm; }
    public void setExpiraEm(Instant expiraEm) { this.expiraEm = expiraEm; }
    public Instant getEncerradaEm() { return encerradaEm; }
    public UUID getEncerradaPor() { return encerradaPor; }
}
