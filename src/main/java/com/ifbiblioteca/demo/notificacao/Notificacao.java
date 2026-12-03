package com.ifbiblioteca.demo.notificacao;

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
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "usuario_id")
    private UUID usuarioId;
    @Enumerated(EnumType.STRING)
    private TipoNotificacao tipo;
    private String mensagem;
    private String referencia;
    @Column(name = "criada_em")
    private Instant criadaEm;
    @Column(name = "enviada_em")
    private Instant enviadaEm;
    @Column(name = "lida_em")
    private Instant lidaEm;

    protected Notificacao() {
    }

    public Notificacao(UUID usuarioId, TipoNotificacao tipo, String mensagem, String referencia, Instant agora) {
        this.usuarioId = usuarioId;
        this.tipo = tipo;
        this.mensagem = mensagem;
        this.referencia = referencia;
        this.criadaEm = agora;
        this.enviadaEm = agora; // canal atual: dentro do sistema
    }

    public Long getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public TipoNotificacao getTipo() { return tipo; }
    public String getMensagem() { return mensagem; }
    public String getReferencia() { return referencia; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getEnviadaEm() { return enviadaEm; }
    public Instant getLidaEm() { return lidaEm; }
    public void setLidaEm(Instant lidaEm) { this.lidaEm = lidaEm; }
}
