package com.ifbiblioteca.demo.circulacao;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.ifbiblioteca.demo.acervo.Exemplar;
import com.ifbiblioteca.demo.acervo.ExemplarRepository;
import com.ifbiblioteca.demo.acervo.ExemplarService;
import com.ifbiblioteca.demo.acervo.Livro;
import com.ifbiblioteca.demo.acervo.LivroRepository;
import com.ifbiblioteca.demo.acervo.SituacaoExemplar;
import com.ifbiblioteca.demo.acervo.AcervoDtos.ExemplarDto;
import com.ifbiblioteca.demo.auditoria.AuditoriaService;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.DevolucaoRequest;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.DevolucaoResposta;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.EmprestimoDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.FilaDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.PenalidadeAcaoRequest;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.PenalidadeDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.SolicitacaoDto;
import com.ifbiblioteca.demo.comum.ApiException;
import com.ifbiblioteca.demo.notificacao.NotificacaoService;
import com.ifbiblioteca.demo.notificacao.TipoNotificacao;
import com.ifbiblioteca.demo.politica.Politica;
import com.ifbiblioteca.demo.politica.PoliticaService;
import com.ifbiblioteca.demo.politica.TipoPenalidade;
import com.ifbiblioteca.demo.usuario.Usuario;
import com.ifbiblioteca.demo.usuario.UsuarioRepository;

import jakarta.persistence.EntityManager;

/**
 * Regras de circulacao: solicitacao/reserva, fila, retirada, devolucao, renovacao e penalidades.
 * Operacoes que disputam o mesmo exemplar usam troca atomica de situacao ou trava pessimista (RNF09).
 */
@Service
public class CirculacaoService {

    private static final Logger log = LoggerFactory.getLogger(CirculacaoService.class);

    private final UsuarioRepository usuarios;
    private final LivroRepository livros;
    private final ExemplarRepository exemplares;
    private final ExemplarService exemplarService;
    private final SolicitacaoRepository solicitacoes;
    private final FilaRepository filas;
    private final EmprestimoRepository emprestimos;
    private final PenalidadeRepository penalidades;
    private final PoliticaService politicas;
    private final BloqueioService bloqueio;
    private final PrazoService prazos;
    private final NotificacaoService notificacoes;
    private final AuditoriaService auditoria;
    private final CirculacaoMapper mapper;
    private final EntityManager em;
    private final TransactionTemplate tx;

    public CirculacaoService(UsuarioRepository usuarios, LivroRepository livros, ExemplarRepository exemplares,
            ExemplarService exemplarService, SolicitacaoRepository solicitacoes, FilaRepository filas,
            EmprestimoRepository emprestimos, PenalidadeRepository penalidades, PoliticaService politicas,
            BloqueioService bloqueio, PrazoService prazos, NotificacaoService notificacoes,
            AuditoriaService auditoria, CirculacaoMapper mapper, EntityManager em, TransactionTemplate tx) {
        this.usuarios = usuarios;
        this.livros = livros;
        this.exemplares = exemplares;
        this.exemplarService = exemplarService;
        this.solicitacoes = solicitacoes;
        this.filas = filas;
        this.emprestimos = emprestimos;
        this.penalidades = penalidades;
        this.politicas = politicas;
        this.bloqueio = bloqueio;
        this.prazos = prazos;
        this.notificacoes = notificacoes;
        this.auditoria = auditoria;
        this.mapper = mapper;
        this.em = em;
        this.tx = tx;
    }

    // ------------------------------------------------------------------ apoio

    private Usuario usuarioComTrava(UUID id) {
        return usuarios.findComTrava(id).orElseThrow(() -> ApiException.naoEncontrado(
                "Usuário não encontrado na Biblioteca (ele precisa ter acessado o módulo ao menos uma vez)."));
    }

    private void exigirSemBloqueio(Usuario u) {
        bloqueio.motivo(u.getId()).ifPresent(m -> {
            throw ApiException.conflito(m);
        });
    }

    private long ocupacao(UUID usuarioId) {
        return emprestimos.countByUsuarioIdAndDevolvidoEmIsNull(usuarioId)
                + solicitacoes.countByUsuarioIdAndSituacao(usuarioId, SituacaoSolicitacao.PRONTA);
    }

    private void exigirLimite(Usuario u, Politica p) {
        if (ocupacao(u.getId()) >= p.getMaxEmprestimos()) {
            throw ApiException.conflito("Limite de " + p.getMaxEmprestimos()
                    + " empréstimos/reservas simultâneos atingido para o seu perfil.");
        }
    }

    private Livro livroAtivo(Long id) {
        return livros.findById(id).filter(Livro::isAtivo)
                .orElseThrow(() -> ApiException.naoEncontrado("Livro não encontrado."));
    }

    private Exemplar exemplarComTravaPorTombo(String tombo) {
        return exemplares.findComTravaPorTombo(tombo.trim())
                .orElseThrow(() -> ApiException.naoEncontrado("Exemplar com tombo " + tombo.trim() + " não encontrado."));
    }

    /** Reserva atomicamente um exemplar disponivel do livro; vazio se nenhum (ou se outro pedido levou antes). */
    private Optional<Exemplar> reservarDisponivel(Long livroId, String motivo, UUID ator) {
        for (Long id : exemplares.idsDisponiveis(livroId)) {
            if (exemplares.trocarSituacao(id, SituacaoExemplar.DISPONIVEL, SituacaoExemplar.RESERVADO) == 1) {
                Exemplar ex = exemplares.findById(id).orElseThrow();
                em.refresh(ex);
                exemplarService.registrarHistorico(id, SituacaoExemplar.DISPONIVEL, SituacaoExemplar.RESERVADO,
                        motivo, ator);
                return Optional.of(ex);
            }
        }
        return Optional.empty();
    }

    private void encerrarFilaSeHouver(UUID usuarioId, Long livroId, Instant agora) {
        filas.findFirstByUsuarioIdAndLivroIdAndSituacao(usuarioId, livroId, SituacaoFila.AGUARDANDO)
                .ifPresent(f -> f.encerrar(SituacaoFila.ATENDIDA, agora));
    }

    /**
     * Exemplar voltou a circular: entrega ao primeiro da fila que puder receber (sem bloqueio e dentro do limite)
     * ou deixa disponivel. Retorna true se ficou reservado para alguem da fila.
     */
    boolean liberarExemplar(Exemplar ex, String motivo, UUID ator) {
        Instant agora = prazos.agora();
        if (!ex.isAtivo()) {
            return false;
        }
        Livro livro = ex.getLivro();
        if (livro.isAtivo()) {
            for (FilaEspera f : filas.findByLivroIdAndSituacaoOrderByIdAsc(livro.getId(), SituacaoFila.AGUARDANDO)) {
                Usuario u = f.getUsuario();
                if (bloqueio.motivo(u.getId()).isPresent() || u.getPerfil() == null) {
                    continue;
                }
                Politica p = politicas.paraPerfil(u.getPerfil());
                if (ocupacao(u.getId()) >= p.getMaxEmprestimos()) {
                    continue;
                }
                Instant expira = agora.plus(Duration.ofHours(p.getJanelaRetiradaHoras()));
                Solicitacao s = solicitacoes.save(new Solicitacao(u, livro, ex, OrigemSolicitacao.FILA, agora, expira));
                exemplarService.mudarSituacao(ex, SituacaoExemplar.RESERVADO,
                        "Reservado para a fila (solicitação " + s.getId() + ")", ator);
                f.encerrar(SituacaoFila.ATENDIDA, agora);
                notificacoes.notificar(u.getId(), TipoNotificacao.RESERVA_PRONTA, "solicitacao:" + s.getId(),
                        "Chegou sua vez: \"" + livro.getTitulo() + "\" está reservado para você. Retire o exemplar "
                                + ex.getTombo() + " no balcão até " + prazos.formatar(expira) + ".");
                return true;
            }
        }
        exemplarService.mudarSituacao(ex, SituacaoExemplar.DISPONIVEL, motivo, ator);
        return false;
    }

    // ------------------------------------------------------------ solicitacao

    /** RF10/RF11: solicita um livro disponivel e reserva um exemplar durante a janela de retirada. */
    @Transactional
    public SolicitacaoDto solicitar(UUID usuarioId, Long livroId, Instant retiradaAte) {
        Usuario u = usuarioComTrava(usuarioId);
        Politica p = politicas.paraUsuario(u);
        Livro livro = livroAtivo(livroId);
        exigirSemBloqueio(u);
        exigirLimite(u, p);
        if (solicitacoes.existsByUsuarioIdAndLivroIdAndSituacao(u.getId(), livroId, SituacaoSolicitacao.PRONTA)
                || emprestimos.existsAtivoDoLivro(u.getId(), livroId)) {
            throw ApiException.conflito("Você já tem uma solicitação ou empréstimo ativo deste livro.");
        }
        Instant agora = prazos.agora();
        Instant limite = agora.plus(Duration.ofHours(p.getJanelaRetiradaHoras()));
        Instant expira = limite;
        if (retiradaAte != null) {
            if (!retiradaAte.isAfter(agora)) {
                throw ApiException.invalido("A data de retirada deve estar no futuro.");
            }
            if (retiradaAte.isAfter(limite)) {
                throw ApiException.invalido("A retirada deve ocorrer em até " + p.getJanelaRetiradaHoras()
                        + " horas (até " + prazos.formatar(limite) + ").");
            }
            expira = retiradaAte;
        }
        Exemplar ex = reservarDisponivel(livroId, "Solicitação online", u.getId()).orElseThrow(() ->
                ApiException.conflito("Nenhum exemplar disponível no momento. Entre na fila de espera."));
        Solicitacao s = solicitacoes.save(new Solicitacao(u, livro, ex, OrigemSolicitacao.ONLINE, agora, expira));
        encerrarFilaSeHouver(u.getId(), livroId, agora);
        notificacoes.notificar(u.getId(), TipoNotificacao.SOLICITACAO_RECEBIDA, "solicitacao:" + s.getId(),
                "Solicitação de \"" + livro.getTitulo() + "\" registrada. Retire o exemplar " + ex.getTombo()
                        + " no balcão até " + prazos.formatar(expira) + ".");
        return mapper.solicitacao(s);
    }

    /** RF13: cancela solicitacao/reserva antes da retirada (dono ou balcao). */
    @Transactional
    public SolicitacaoDto cancelar(Long solicitacaoId, UUID ator, boolean balcao) {
        Solicitacao s = solicitacoes.findComTrava(solicitacaoId)
                .orElseThrow(() -> ApiException.naoEncontrado("Solicitação não encontrada."));
        boolean dono = s.getUsuario().getId().equals(ator);
        if (!dono && !balcao) {
            throw ApiException.proibido("Seu perfil não tem acesso a esta ação.");
        }
        if (s.getSituacao() != SituacaoSolicitacao.PRONTA) {
            throw ApiException.conflito("Só é possível cancelar antes da retirada.");
        }
        s.encerrar(SituacaoSolicitacao.CANCELADA, prazos.agora(), ator);
        Exemplar ex = exemplares.findComTrava(s.getExemplar().getId()).orElseThrow();
        if (ex.getSituacao() == SituacaoExemplar.RESERVADO) {
            liberarExemplar(ex, "Solicitação " + s.getId() + " cancelada", ator);
        }
        if (!dono) {
            auditoria.registrar(ator, "SOLICITACAO_CANCELADA", "solicitacao", s.getId(), "pelo balcão");
        }
        return mapper.solicitacao(s);
    }

    /** RF11: expira reservas nao retiradas; idempotente e seguro para rodar de novo apos reinicio (RNF10). */
    public int expirarReservasVencidas() {
        int total = 0;
        for (Long id : solicitacoes.idsVencidas(prazos.agora())) {
            try {
                Boolean ok = tx.execute(st -> expirar(id));
                if (Boolean.TRUE.equals(ok)) {
                    total++;
                }
            } catch (RuntimeException e) {
                log.warn("Falha ao expirar solicitação {}: {}", id, e.getClass().getSimpleName());
            }
        }
        if (total > 0) {
            log.info("Reservas expiradas: {}", total);
        }
        return total;
    }

    private boolean expirar(Long id) {
        Solicitacao s = solicitacoes.findComTrava(id).orElse(null);
        Instant agora = prazos.agora();
        if (s == null || s.getSituacao() != SituacaoSolicitacao.PRONTA || !s.getExpiraEm().isBefore(agora)) {
            return false;
        }
        s.encerrar(SituacaoSolicitacao.EXPIRADA, agora, null);
        Exemplar ex = exemplares.findComTrava(s.getExemplar().getId()).orElseThrow();
        if (ex.getSituacao() == SituacaoExemplar.RESERVADO) {
            liberarExemplar(ex, "Reserva " + s.getId() + " expirada", null);
        }
        notificacoes.notificar(s.getUsuario().getId(), TipoNotificacao.RESERVA_EXPIRADA, "solicitacao:" + s.getId(),
                "Sua reserva de \"" + s.getLivro().getTitulo() + "\" expirou porque o exemplar não foi retirado no prazo.");
        return true;
    }

    // ------------------------------------------------------------------- fila

    /** RF12: entra na fila quando nao ha exemplar disponivel. */
    @Transactional
    public FilaDto entrarNaFila(UUID usuarioId, Long livroId) {
        Usuario u = usuarioComTrava(usuarioId);
        politicas.paraUsuario(u);
        Livro livro = livroAtivo(livroId);
        exigirSemBloqueio(u);
        if (!exemplares.idsDisponiveis(livroId).isEmpty()) {
            throw ApiException.conflito("Há exemplar disponível: faça a solicitação em vez de entrar na fila.");
        }
        if (filas.findFirstByUsuarioIdAndLivroIdAndSituacao(usuarioId, livroId, SituacaoFila.AGUARDANDO).isPresent()) {
            throw ApiException.conflito("Você já está na fila deste livro.");
        }
        if (solicitacoes.existsByUsuarioIdAndLivroIdAndSituacao(usuarioId, livroId, SituacaoSolicitacao.PRONTA)
                || emprestimos.existsAtivoDoLivro(usuarioId, livroId)) {
            throw ApiException.conflito("Você já tem uma solicitação ou empréstimo ativo deste livro.");
        }
        FilaEspera f = filas.save(new FilaEspera(u, livro, prazos.agora()));
        return mapper.fila(f);
    }

    @Transactional
    public void sairDaFila(UUID usuarioId, Long livroId) {
        FilaEspera f = filas.findFirstByUsuarioIdAndLivroIdAndSituacao(usuarioId, livroId, SituacaoFila.AGUARDANDO)
                .orElseThrow(() -> ApiException.naoEncontrado("Você não está na fila deste livro."));
        f.encerrar(SituacaoFila.CANCELADA, prazos.agora());
    }

    // ----------------------------------------------------------------- balcao

    /** RF14: confirma a retirada pelo tombo e inicia o prazo do emprestimo. */
    @Transactional
    public EmprestimoDto confirmarRetirada(String tombo, Long solicitacaoId, UUID atendente) {
        Exemplar ex = exemplarComTravaPorTombo(tombo);
        Solicitacao s = solicitacoes.findFirstByExemplarIdAndSituacao(ex.getId(), SituacaoSolicitacao.PRONTA)
                .orElseThrow(() -> ApiException.conflito("Não há reserva pronta para o exemplar " + ex.getTombo() + "."));
        if (solicitacaoId != null && !solicitacaoId.equals(s.getId())) {
            Solicitacao outra = solicitacoes.findById(solicitacaoId).orElse(null);
            String esperado = outra != null ? " O exemplar reservado para essa solicitação é o "
                    + outra.getExemplar().getTombo() + "." : "";
            throw ApiException.conflito("O exemplar informado não corresponde à solicitação." + esperado);
        }
        s = solicitacoes.findComTrava(s.getId()).orElseThrow();
        if (s.getSituacao() != SituacaoSolicitacao.PRONTA) {
            throw ApiException.conflito("A solicitação não está mais pronta para retirada.");
        }
        Usuario u = usuarioComTrava(s.getUsuario().getId());
        exigirSemBloqueio(u);
        Politica p = politicas.paraUsuario(u);
        Instant agora = prazos.agora();
        s.encerrar(SituacaoSolicitacao.RETIRADA, agora, atendente);
        Emprestimo e = emprestimos.save(new Emprestimo(u, ex, s, agora, prazos.vencimento(agora, p.getPrazoDias()),
                atendente));
        exemplarService.mudarSituacao(ex, SituacaoExemplar.EMPRESTADO, "Retirada (empréstimo " + e.getId() + ")", atendente);
        auditoria.registrar(atendente, "RETIRADA", "emprestimo", e.getId(),
                "tombo=" + ex.getTombo() + " solicitacao=" + s.getId() + " leitor=" + u.getId());
        return mapper.emprestimo(e);
    }

    /** RF16: emprestimo direto no balcao, para quem esta presente sem solicitacao previa. */
    @Transactional
    public EmprestimoDto emprestimoDireto(String tombo, UUID usuarioId, UUID atendente) {
        Usuario u = usuarioComTrava(usuarioId);
        Politica p = politicas.paraUsuario(u);
        Exemplar ex = exemplarComTravaPorTombo(tombo);
        if (ex.getSituacao() == SituacaoExemplar.RESERVADO) {
            Optional<Solicitacao> s = solicitacoes.findFirstByExemplarIdAndSituacao(ex.getId(), SituacaoSolicitacao.PRONTA);
            if (s.isPresent() && s.get().getUsuario().getId().equals(usuarioId)) {
                return confirmarRetirada(tombo, s.get().getId(), atendente);
            }
            throw ApiException.conflito("Exemplar reservado para outro leitor.");
        }
        if (!ex.isAtivo() || ex.getSituacao() != SituacaoExemplar.DISPONIVEL) {
            throw ApiException.conflito("Exemplar indisponível (situação: " + ex.getSituacao() + ").");
        }
        if (!ex.getLivro().isAtivo()) {
            throw ApiException.conflito("Livro inativo.");
        }
        exigirSemBloqueio(u);
        exigirLimite(u, p);
        if (emprestimos.existsAtivoDoLivro(usuarioId, ex.getLivro().getId())) {
            throw ApiException.conflito("O leitor já tem um empréstimo ativo deste livro.");
        }
        Instant agora = prazos.agora();
        Emprestimo e = emprestimos.save(new Emprestimo(u, ex, null, agora, prazos.vencimento(agora, p.getPrazoDias()),
                atendente));
        exemplarService.mudarSituacao(ex, SituacaoExemplar.EMPRESTADO, "Empréstimo direto " + e.getId(), atendente);
        encerrarFilaSeHouver(usuarioId, ex.getLivro().getId(), agora);
        auditoria.registrar(atendente, "EMPRESTIMO_DIRETO", "emprestimo", e.getId(),
                "tombo=" + ex.getTombo() + " leitor=" + u.getId());
        return mapper.emprestimo(e);
    }

    /** RF15/RF20: registra a devolucao, calcula atraso/penalidade e atende a fila. */
    @Transactional
    public DevolucaoResposta registrarDevolucao(DevolucaoRequest r, UUID atendente) {
        Exemplar ex = exemplarComTravaPorTombo(r.tombo());
        Emprestimo e = emprestimos.findFirstByExemplarIdAndDevolvidoEmIsNull(ex.getId())
                .orElseThrow(() -> ApiException.conflito("O exemplar " + ex.getTombo() + " não está emprestado."));
        Instant agora = prazos.agora();
        e.setDevolvidoEm(agora);
        e.setAtendenteDevolucao(atendente);
        e.setEstadoDevolucao(r.estadoConservacao());
        e.setObservacao(r.observacao());
        if (r.estadoConservacao() != null) {
            ex.setEstadoConservacao(r.estadoConservacao());
        }
        long dias = prazos.diasAtraso(e.getVencimento(), agora);
        Penalidade pen = dias > 0 ? aplicarPenalidade(e, (int) dias, agora) : null;
        boolean paraFila = false;
        if (Boolean.TRUE.equals(r.enviarParaManutencao())) {
            exemplarService.mudarSituacao(ex, SituacaoExemplar.MANUTENCAO, "Devolvido e enviado para manutenção", atendente);
        } else {
            paraFila = liberarExemplar(ex, "Devolução (empréstimo " + e.getId() + ")", atendente);
        }
        auditoria.registrar(atendente, "DEVOLUCAO", "emprestimo", e.getId(),
                "tombo=" + ex.getTombo() + " diasAtraso=" + dias + (r.estadoConservacao() != null
                        ? " estado=" + r.estadoConservacao() : ""));
        return new DevolucaoResposta(mapper.emprestimo(e), dias, pen == null ? null : mapper.penalidade(pen),
                ex.getSituacao(), paraFila);
    }

    private Penalidade aplicarPenalidade(Emprestimo e, int dias, Instant agora) {
        Usuario u = e.getUsuario();
        if (u.getPerfil() == null) {
            return null;
        }
        Politica p = politicas.paraPerfil(u.getPerfil());
        Penalidade pen = switch (p.getTipoPenalidade()) {
            case MULTA -> new Penalidade(u, e, TipoPenalidade.MULTA, dias,
                    p.getMultaDiaria().multiply(BigDecimal.valueOf(dias)), null, agora);
            case SUSPENSAO -> new Penalidade(u, e, TipoPenalidade.SUSPENSAO, dias, null,
                    agora.plus(Duration.ofDays((long) dias * p.getDiasSuspensaoPorDiaAtraso())), agora);
            case NENHUMA -> null;
        };
        return pen == null ? null : penalidades.save(pen);
    }

    /** RF22: quitacao (multa) ou dispensa, sempre com justificativa. */
    @Transactional
    public PenalidadeDto resolverPenalidade(Long id, PenalidadeAcaoRequest r, UUID atendente) {
        Penalidade p = penalidades.findComTrava(id)
                .orElseThrow(() -> ApiException.naoEncontrado("Penalidade não encontrada."));
        if (p.getSituacao() != SituacaoPenalidade.PENDENTE) {
            throw ApiException.conflito("Esta penalidade já foi resolvida.");
        }
        SituacaoPenalidade nova;
        if (r.acao() == CirculacaoDtos.AcaoPenalidade.QUITAR) {
            if (p.getTipo() != TipoPenalidade.MULTA) {
                throw ApiException.conflito("Só multas podem ser quitadas; use DISPENSAR para suspensões.");
            }
            nova = SituacaoPenalidade.QUITADA;
        } else {
            nova = SituacaoPenalidade.DISPENSADA;
        }
        p.resolver(nova, r.justificativa().trim(), atendente, prazos.agora());
        auditoria.registrar(atendente, "PENALIDADE_" + nova, "penalidade", p.getId(), r.justificativa().trim());
        return mapper.penalidade(p);
    }

    // -------------------------------------------------------------- renovacao

    /** RF17: renovacao online pelo dono. */
    @Transactional
    public EmprestimoDto renovar(Long emprestimoId, UUID usuarioId) {
        Emprestimo e = emprestimos.findComTrava(emprestimoId)
                .orElseThrow(() -> ApiException.naoEncontrado("Empréstimo não encontrado."));
        if (!e.getUsuario().getId().equals(usuarioId)) {
            throw ApiException.proibido("Só o titular pode renovar o empréstimo.");
        }
        if (!e.isAtivo()) {
            throw ApiException.conflito("Este empréstimo já foi devolvido.");
        }
        Usuario u = e.getUsuario();
        Politica p = politicas.paraUsuario(u);
        if (e.getRenovacoes() >= p.getMaxRenovacoes()) {
            throw ApiException.conflito("Limite de " + p.getMaxRenovacoes() + " renovações atingido.");
        }
        exigirSemBloqueio(u);
        Long livroId = e.getExemplar().getLivro().getId();
        if (filas.countByLivroIdAndSituacao(livroId, SituacaoFila.AGUARDANDO) > 0) {
            throw ApiException.conflito("Renovação indisponível: há leitores na fila de espera por este livro.");
        }
        Instant agora = prazos.agora();
        e.setVencimento(prazos.vencimento(agora, p.getPrazoDias()));
        e.setRenovacoes(e.getRenovacoes() + 1);
        return mapper.emprestimo(e);
    }

    // ------------------------------------------------- situacao de exemplares

    /** RF05: alteracao manual (manutencao, extravio, baixa, volta a disponivel). */
    @Transactional
    public ExemplarDto alterarSituacao(Long exemplarId, SituacaoExemplar nova, String motivo, UUID ator) {
        Exemplar ex = exemplares.findComTrava(exemplarId)
                .orElseThrow(() -> ApiException.naoEncontrado("Exemplar não encontrado."));
        SituacaoExemplar atual = ex.getSituacao();
        if (nova == SituacaoExemplar.EMPRESTADO || nova == SituacaoExemplar.RESERVADO) {
            throw ApiException.invalido("Use solicitação, retirada ou empréstimo direto para emprestar/reservar.");
        }
        if (atual == SituacaoExemplar.EMPRESTADO) {
            throw ApiException.conflito("Exemplar com empréstimo ativo: registre a devolução antes.");
        }
        if (atual == SituacaoExemplar.RESERVADO) {
            throw ApiException.conflito("Exemplar reservado: cancele a solicitação antes.");
        }
        if (!ex.isAtivo() && nova != SituacaoExemplar.BAIXADO) {
            throw ApiException.conflito("Exemplar baixado não volta a circular.");
        }
        if (nova == SituacaoExemplar.DISPONIVEL) {
            liberarExemplar(ex, motivo == null ? "Liberado pelo balcão" : motivo, ator);
        } else {
            exemplarService.mudarSituacao(ex, nova, motivo, ator);
            if (nova == SituacaoExemplar.BAIXADO) {
                ex.setAtivo(false);
            }
        }
        auditoria.registrar(ator, "EXEMPLAR_SITUACAO", "exemplar", ex.getId(), atual + " -> " + ex.getSituacao());
        return ExemplarDto.de(ex);
    }

    /** Exclusao logica do exemplar (baixa). */
    @Transactional
    public ExemplarDto baixar(Long exemplarId, UUID ator) {
        return alterarSituacao(exemplarId, SituacaoExemplar.BAIXADO, "Baixa do acervo", ator);
    }

    // ------------------------------------------------------------- consultas

    @Transactional(readOnly = true)
    public List<SolicitacaoDto> solicitacoesProntas(UUID usuarioId) {
        return solicitacoes.doUsuario(usuarioId, SituacaoSolicitacao.PRONTA).stream().map(mapper::solicitacao).toList();
    }
}
