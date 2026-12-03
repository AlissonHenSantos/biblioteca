package com.ifbiblioteca.demo.acervo;

import java.time.Instant;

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
@Table(name = "exemplar")
public class Exemplar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livro_id")
    private Livro livro;
    private String tombo;
    private String localizacao;
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_conservacao")
    private EstadoConservacao estadoConservacao = EstadoConservacao.BOM;
    @Enumerated(EnumType.STRING)
    private SituacaoExemplar situacao = SituacaoExemplar.DISPONIVEL;
    private boolean ativo = true;
    @Column(name = "criado_em")
    private Instant criadoEm;

    public Long getId() { return id; }
    public Livro getLivro() { return livro; }
    public void setLivro(Livro livro) { this.livro = livro; }
    public String getTombo() { return tombo; }
    public void setTombo(String tombo) { this.tombo = tombo; }
    public String getLocalizacao() { return localizacao; }
    public void setLocalizacao(String localizacao) { this.localizacao = localizacao; }
    public EstadoConservacao getEstadoConservacao() { return estadoConservacao; }
    public void setEstadoConservacao(EstadoConservacao e) { this.estadoConservacao = e; }
    public SituacaoExemplar getSituacao() { return situacao; }
    public void setSituacao(SituacaoExemplar situacao) { this.situacao = situacao; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
}
