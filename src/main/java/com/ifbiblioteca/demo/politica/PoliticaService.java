package com.ifbiblioteca.demo.politica;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifbiblioteca.demo.auditoria.AuditoriaService;
import com.ifbiblioteca.demo.comum.ApiException;
import com.ifbiblioteca.demo.usuario.Perfil;
import com.ifbiblioteca.demo.usuario.Usuario;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Service
public class PoliticaService {

    public record PoliticaRequest(
            @NotNull @Min(0) @Max(50) Integer maxEmprestimos,
            @NotNull @Min(1) @Max(365) Integer prazoDias,
            @NotNull @Min(0) @Max(50) Integer maxRenovacoes,
            @NotNull @Min(1) @Max(720) Integer janelaRetiradaHoras,
            @NotNull TipoPenalidade tipoPenalidade,
            @DecimalMin("0.00") BigDecimal multaDiaria,
            @Min(0) @Max(365) Integer diasSuspensaoPorDiaAtraso) {
    }

    private final PoliticaRepository repo;
    private final AuditoriaService auditoria;
    private final Clock clock;

    public PoliticaService(PoliticaRepository repo, AuditoriaService auditoria, Clock clock) {
        this.repo = repo;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Politica> listar() {
        return repo.findAll();
    }

    public Politica paraPerfil(Perfil perfil) {
        if (perfil == null) {
            throw ApiException.proibido("Seu perfil não permite empréstimos na Biblioteca.");
        }
        return repo.findById(perfil)
                .orElseThrow(() -> ApiException.conflito("Não há política configurada para o perfil " + perfil + "."));
    }

    public Politica paraUsuario(Usuario u) {
        return paraPerfil(u.getPerfil());
    }

    @Transactional
    public Politica atualizar(Perfil perfil, PoliticaRequest r, UUID ator) {
        if (r.tipoPenalidade() == TipoPenalidade.MULTA && r.multaDiaria() == null) {
            throw ApiException.invalido("multaDiaria é obrigatória quando a penalidade é MULTA.");
        }
        if (r.tipoPenalidade() == TipoPenalidade.SUSPENSAO && r.diasSuspensaoPorDiaAtraso() == null) {
            throw ApiException.invalido("diasSuspensaoPorDiaAtraso é obrigatório quando a penalidade é SUSPENSAO.");
        }
        Politica p = repo.findById(perfil).orElseThrow(() -> ApiException.naoEncontrado("Perfil sem política."));
        p.setMaxEmprestimos(r.maxEmprestimos());
        p.setPrazoDias(r.prazoDias());
        p.setMaxRenovacoes(r.maxRenovacoes());
        p.setJanelaRetiradaHoras(r.janelaRetiradaHoras());
        p.setTipoPenalidade(r.tipoPenalidade());
        p.setMultaDiaria(r.multaDiaria());
        p.setDiasSuspensaoPorDiaAtraso(r.diasSuspensaoPorDiaAtraso());
        p.setAtualizadoEm(clock.instant());
        p.setAtualizadoPor(ator);
        auditoria.registrar(ator, "POLITICA_ALTERADA", "politica", perfil,
                "limite=" + r.maxEmprestimos() + " prazo=" + r.prazoDias() + " renov=" + r.maxRenovacoes()
                        + " janela=" + r.janelaRetiradaHoras() + "h penalidade=" + r.tipoPenalidade());
        return p;
    }
}
