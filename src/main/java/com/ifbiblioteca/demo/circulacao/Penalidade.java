package com.ifbiblioteca.demo.circulacao;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.ifbiblioteca.demo.politica.TipoPenalidade;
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
@Table(name = "penalidade")
public class Penalidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "emprestimo_id")
    private Emprestimo emprestimo;
    @Enumerated(EnumType.STRING)
    private TipoPenalidade tipo;
    @Column(name = "dias_atraso")
    private int diasAtraso;
    private BigDecimal valor;
    @Column(name = "suspensao_ate")
    private Instant suspensaoAte;
    @Enumerated(EnumType.STRING)
    private SituacaoPenalidade situacao = SituacaoPenalidade.PENDENTE;
    private String justificativa;
    @Column(name = "resolvida_por")
    private UUID resolvidaPor;
    @Column(name = "resolvida_em")
    private Instant resolvidaEm;
    @Column(name = "criada_em")
    private Instant criadaEm;

    protected Penalidade() {
    }

    public Penalidade(Usuario usuario, Emprestimo emprestimo, TipoPenalidade tipo, int diasAtraso, BigDecimal valor,
            Instant suspensaoAte, Instant criadaEm) {
        this.usuario = usuario;
        this.emprestimo = emprestimo;
        this.tipo = tipo;
        this.diasAtraso = diasAtraso;
        this.valor = valor;
        this.suspensaoAte = suspensaoAte;
        this.criadaEm = criadaEm;
    }

    public void resolver(SituacaoPenalidade nova, String justificativa, UUID por, Instant quando) {
        this.situacao = nova;
        this.justificativa = justificativa;
        this.resolvidaPor = por;
        this.resolvidaEm = quando;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Emprestimo getEmprestimo() { return emprestimo; }
    public TipoPenalidade getTipo() { return tipo; }
    public int getDiasAtraso() { return diasAtraso; }
    public BigDecimal getValor() { return valor; }
    public Instant getSuspensaoAte() { return suspensaoAte; }
    public SituacaoPenalidade getSituacao() { return situacao; }
    public String getJustificativa() { return justificativa; }
    public UUID getResolvidaPor() { return resolvidaPor; }
    public Instant getResolvidaEm() { return resolvidaEm; }
    public Instant getCriadaEm() { return criadaEm; }
}
