package com.ifbiblioteca.demo.auditoria;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "auditoria")
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "usuario_id")
    private UUID usuarioId;
    private String acao;
    private String entidade;
    @Column(name = "entidade_id")
    private String entidadeId;
    private String detalhe;
    private Instant quando;

    protected Auditoria() {
    }

    public Auditoria(UUID usuarioId, String acao, String entidade, String entidadeId, String detalhe, Instant quando) {
        this.usuarioId = usuarioId;
        this.acao = acao;
        this.entidade = entidade;
        this.entidadeId = entidadeId;
        this.detalhe = detalhe;
        this.quando = quando;
    }

    public Long getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public String getAcao() { return acao; }
    public String getEntidade() { return entidade; }
    public String getEntidadeId() { return entidadeId; }
    public String getDetalhe() { return detalhe; }
    public Instant getQuando() { return quando; }
}
