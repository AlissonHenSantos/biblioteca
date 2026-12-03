package com.ifbiblioteca.demo.circulacao;

import java.time.Instant;
import java.util.UUID;

import com.ifbiblioteca.demo.acervo.EstadoConservacao;
import com.ifbiblioteca.demo.acervo.Exemplar;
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
@Table(name = "emprestimo")
public class Emprestimo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exemplar_id")
    private Exemplar exemplar;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitacao_id")
    private Solicitacao solicitacao;
    @Column(name = "retirada_em")
    private Instant retiradaEm;
    private Instant vencimento;
    @Column(name = "devolvido_em")
    private Instant devolvidoEm;
    private int renovacoes;
    @Column(name = "atendente_retirada")
    private UUID atendenteRetirada;
    @Column(name = "atendente_devolucao")
    private UUID atendenteDevolucao;
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_devolucao")
    private EstadoConservacao estadoDevolucao;
    private String observacao;

    protected Emprestimo() {
    }

    public Emprestimo(Usuario usuario, Exemplar exemplar, Solicitacao solicitacao, Instant retiradaEm,
            Instant vencimento, UUID atendenteRetirada) {
        this.usuario = usuario;
        this.exemplar = exemplar;
        this.solicitacao = solicitacao;
        this.retiradaEm = retiradaEm;
        this.vencimento = vencimento;
        this.atendenteRetirada = atendenteRetirada;
    }

    public boolean isAtivo() {
        return devolvidoEm == null;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Exemplar getExemplar() { return exemplar; }
    public Solicitacao getSolicitacao() { return solicitacao; }
    public Instant getRetiradaEm() { return retiradaEm; }
    public Instant getVencimento() { return vencimento; }
    public void setVencimento(Instant vencimento) { this.vencimento = vencimento; }
    public Instant getDevolvidoEm() { return devolvidoEm; }
    public void setDevolvidoEm(Instant devolvidoEm) { this.devolvidoEm = devolvidoEm; }
    public int getRenovacoes() { return renovacoes; }
    public void setRenovacoes(int renovacoes) { this.renovacoes = renovacoes; }
    public UUID getAtendenteRetirada() { return atendenteRetirada; }
    public UUID getAtendenteDevolucao() { return atendenteDevolucao; }
    public void setAtendenteDevolucao(UUID v) { this.atendenteDevolucao = v; }
    public EstadoConservacao getEstadoDevolucao() { return estadoDevolucao; }
    public void setEstadoDevolucao(EstadoConservacao v) { this.estadoDevolucao = v; }
    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }
}
