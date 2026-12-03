package com.ifbiblioteca.demo.acervo;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifbiblioteca.demo.acervo.AcervoDtos.ExemplarDto;
import com.ifbiblioteca.demo.acervo.AcervoDtos.ExemplarRequest;
import com.ifbiblioteca.demo.acervo.AcervoDtos.ExemplarUpdate;
import com.ifbiblioteca.demo.acervo.AcervoDtos.HistoricoDto;
import com.ifbiblioteca.demo.auditoria.AuditoriaService;
import com.ifbiblioteca.demo.comum.ApiException;

@Service
public class ExemplarService {

    private final ExemplarRepository repo;
    private final ExemplarHistoricoRepository historico;
    private final LivroRepository livros;
    private final AuditoriaService auditoria;
    private final Clock clock;

    public ExemplarService(ExemplarRepository repo, ExemplarHistoricoRepository historico, LivroRepository livros,
            AuditoriaService auditoria, Clock clock) {
        this.repo = repo;
        this.historico = historico;
        this.livros = livros;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    /** Altera a situacao registrando historico (RF05). */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void mudarSituacao(Exemplar ex, SituacaoExemplar nova, String motivo, UUID ator) {
        SituacaoExemplar anterior = ex.getSituacao();
        if (anterior == nova) {
            return;
        }
        ex.setSituacao(nova);
        registrarHistorico(ex.getId(), anterior, nova, motivo, ator);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void registrarHistorico(Long exemplarId, SituacaoExemplar anterior, SituacaoExemplar nova, String motivo,
            UUID ator) {
        String m = motivo != null && motivo.length() > 500 ? motivo.substring(0, 500) : motivo;
        historico.save(new ExemplarHistorico(exemplarId, anterior, nova, m, ator, clock.instant()));
    }

    @Transactional
    public ExemplarDto criar(ExemplarRequest r, UUID ator) {
        Livro livro = livros.findById(r.livroId()).filter(Livro::isAtivo)
                .orElseThrow(() -> ApiException.naoEncontrado("Livro não encontrado ou inativo."));
        String tombo = r.tombo().trim();
        if (repo.existsByTombo(tombo)) {
            throw ApiException.conflito("Já existe exemplar com o tombo " + tombo + ".");
        }
        Exemplar e = new Exemplar();
        e.setLivro(livro);
        e.setTombo(tombo);
        e.setLocalizacao(r.localizacao());
        if (r.estadoConservacao() != null) {
            e.setEstadoConservacao(r.estadoConservacao());
        }
        e.setSituacao(SituacaoExemplar.DISPONIVEL);
        e.setCriadoEm(clock.instant());
        repo.save(e);
        registrarHistorico(e.getId(), null, SituacaoExemplar.DISPONIVEL, "Cadastro", ator);
        auditoria.registrar(ator, "EXEMPLAR_CRIADO", "exemplar", e.getId(), "tombo=" + tombo + " livro=" + livro.getId());
        return ExemplarDto.de(e);
    }

    @Transactional
    public ExemplarDto atualizar(Long id, ExemplarUpdate r, UUID ator) {
        Exemplar e = repo.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Exemplar não encontrado."));
        e.setLocalizacao(r.localizacao());
        if (r.estadoConservacao() != null) {
            e.setEstadoConservacao(r.estadoConservacao());
        }
        auditoria.registrar(ator, "EXEMPLAR_EDITADO", "exemplar", id, null);
        return ExemplarDto.de(e);
    }

    @Transactional(readOnly = true)
    public ExemplarDto porTombo(String tombo) {
        return repo.findByTombo(tombo.trim()).map(ExemplarDto::de)
                .orElseThrow(() -> ApiException.naoEncontrado("Exemplar não encontrado."));
    }

    @Transactional(readOnly = true)
    public ExemplarDto porId(Long id) {
        return repo.findById(id).map(ExemplarDto::de)
                .orElseThrow(() -> ApiException.naoEncontrado("Exemplar não encontrado."));
    }

    @Transactional(readOnly = true)
    public List<ExemplarDto> doLivro(Long livroId) {
        return repo.findByLivroIdOrderByTombo(livroId).stream().map(ExemplarDto::de).toList();
    }

    @Transactional(readOnly = true)
    public List<HistoricoDto> historico(Long id) {
        if (!repo.existsById(id)) {
            throw ApiException.naoEncontrado("Exemplar não encontrado.");
        }
        return historico.findByExemplarIdOrderByQuandoDescIdDesc(id).stream().map(HistoricoDto::de).toList();
    }
}
