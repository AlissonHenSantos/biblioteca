package com.ifbiblioteca.demo.acervo;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "exemplar_historico")
public class ExemplarHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "exemplar_id")
    private Long exemplarId;
    @Enumerated(EnumType.STRING)
    @Column(name = "situacao_anterior")
    private SituacaoExemplar situacaoAnterior;
    @Enumerated(EnumType.STRING)
    @Column(name = "situacao_nova")
    private SituacaoExemplar situacaoNova;
    private String motivo;
    @Column(name = "usuario_id")
    private UUID usuarioId;
    private Instant quando;

    protected ExemplarHistorico() {
    }

    public ExemplarHistorico(Long exemplarId, SituacaoExemplar anterior, SituacaoExemplar nova, String motivo,
            UUID usuarioId, Instant quando) {
        this.exemplarId = exemplarId;
        this.situacaoAnterior = anterior;
        this.situacaoNova = nova;
        this.motivo = motivo;
        this.usuarioId = usuarioId;
        this.quando = quando;
    }

    public Long getId() { return id; }
    public Long getExemplarId() { return exemplarId; }
    public SituacaoExemplar getSituacaoAnterior() { return situacaoAnterior; }
    public SituacaoExemplar getSituacaoNova() { return situacaoNova; }
    public String getMotivo() { return motivo; }
    public UUID getUsuarioId() { return usuarioId; }
    public Instant getQuando() { return quando; }
}
