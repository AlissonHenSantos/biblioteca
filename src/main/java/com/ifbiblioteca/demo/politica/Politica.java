package com.ifbiblioteca.demo.politica;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.ifbiblioteca.demo.usuario.Perfil;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** RF27: limites e prazos por perfil, editaveis sem deploy. */
@Entity
@Table(name = "politica")
public class Politica {

    @Id
    @Enumerated(EnumType.STRING)
    private Perfil perfil;
    @Column(name = "max_emprestimos")
    private int maxEmprestimos;
    @Column(name = "prazo_dias")
    private int prazoDias;
    @Column(name = "max_renovacoes")
    private int maxRenovacoes;
    @Column(name = "janela_retirada_horas")
    private int janelaRetiradaHoras;
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_penalidade")
    private TipoPenalidade tipoPenalidade = TipoPenalidade.NENHUMA;
    @Column(name = "multa_diaria")
    private BigDecimal multaDiaria;
    @Column(name = "dias_suspensao_por_dia_atraso")
    private Integer diasSuspensaoPorDiaAtraso;
    @Column(name = "atualizado_em")
    private Instant atualizadoEm;
    @Column(name = "atualizado_por")
    private UUID atualizadoPor;

    public Perfil getPerfil() { return perfil; }
    public int getMaxEmprestimos() { return maxEmprestimos; }
    public void setMaxEmprestimos(int v) { this.maxEmprestimos = v; }
    public int getPrazoDias() { return prazoDias; }
    public void setPrazoDias(int v) { this.prazoDias = v; }
    public int getMaxRenovacoes() { return maxRenovacoes; }
    public void setMaxRenovacoes(int v) { this.maxRenovacoes = v; }
    public int getJanelaRetiradaHoras() { return janelaRetiradaHoras; }
    public void setJanelaRetiradaHoras(int v) { this.janelaRetiradaHoras = v; }
    public TipoPenalidade getTipoPenalidade() { return tipoPenalidade; }
    public void setTipoPenalidade(TipoPenalidade v) { this.tipoPenalidade = v; }
    public BigDecimal getMultaDiaria() { return multaDiaria; }
    public void setMultaDiaria(BigDecimal v) { this.multaDiaria = v; }
    public Integer getDiasSuspensaoPorDiaAtraso() { return diasSuspensaoPorDiaAtraso; }
    public void setDiasSuspensaoPorDiaAtraso(Integer v) { this.diasSuspensaoPorDiaAtraso = v; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(Instant v) { this.atualizadoEm = v; }
    public UUID getAtualizadoPor() { return atualizadoPor; }
    public void setAtualizadoPor(UUID v) { this.atualizadoPor = v; }
}
