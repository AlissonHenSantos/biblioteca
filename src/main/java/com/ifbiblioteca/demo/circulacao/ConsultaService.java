package com.ifbiblioteca.demo.circulacao;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.EmprestimoDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.MeusEmprestimos;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.Pendencias;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.PoliticaResumo;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.SolicitacaoDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.UsuarioDetalhe;
import com.ifbiblioteca.demo.comum.ApiException;
import com.ifbiblioteca.demo.comum.Pagina;
import com.ifbiblioteca.demo.politica.PoliticaRepository;
import com.ifbiblioteca.demo.usuario.Usuario;
import com.ifbiblioteca.demo.usuario.UsuarioRepository;

/** Consultas de leitor (RF18) e de balcao (RF19). */
@Service
@Transactional(readOnly = true)
public class ConsultaService {

    public enum FiltroEmprestimo { ATIVOS, ATRASADOS, DEVOLVIDOS, TODOS }

    private static final Instant SEM_LIMITE = Instant.parse("9999-12-31T00:00:00Z");

    private final EmprestimoRepository emprestimos;
    private final SolicitacaoRepository solicitacoes;
    private final FilaRepository filas;
    private final PenalidadeRepository penalidades;
    private final UsuarioRepository usuarios;
    private final PoliticaRepository politicas;
    private final BloqueioService bloqueio;
    private final PrazoService prazos;
    private final CirculacaoMapper mapper;

    public ConsultaService(EmprestimoRepository emprestimos, SolicitacaoRepository solicitacoes, FilaRepository filas,
            PenalidadeRepository penalidades, UsuarioRepository usuarios, PoliticaRepository politicas,
            BloqueioService bloqueio, PrazoService prazos, CirculacaoMapper mapper) {
        this.emprestimos = emprestimos;
        this.solicitacoes = solicitacoes;
        this.filas = filas;
        this.penalidades = penalidades;
        this.usuarios = usuarios;
        this.politicas = politicas;
        this.bloqueio = bloqueio;
        this.prazos = prazos;
        this.mapper = mapper;
    }

    public MeusEmprestimos meus(UUID usuarioId, int pagina, int tamanho) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(() -> ApiException.naoEncontrado("Usuário não encontrado."));
        PoliticaResumo pol = u.getPerfil() == null ? null : politicas.findById(u.getPerfil())
                .map(p -> new PoliticaResumo(p.getMaxEmprestimos(), p.getPrazoDias(), p.getMaxRenovacoes(),
                        p.getJanelaRetiradaHoras()))
                .orElse(null);
        String motivo = bloqueio.motivo(usuarioId).orElse(null);
        var historico = emprestimos.historicoDoUsuario(usuarioId,
                Pagina.pageable(pagina, tamanho, Sort.by(Sort.Direction.DESC, "devolvidoEm")));
        return new MeusEmprestimos(motivo != null, motivo, pol,
                emprestimos.ativosDoUsuario(usuarioId).stream().map(mapper::emprestimo).toList(),
                solicitacoes.doUsuario(usuarioId, SituacaoSolicitacao.PRONTA).stream().map(mapper::solicitacao).toList(),
                filas.doUsuario(usuarioId, SituacaoFila.AGUARDANDO).stream().map(mapper::fila).toList(),
                penalidades.findByUsuarioIdAndSituacaoOrderByCriadaEmDesc(usuarioId, SituacaoPenalidade.PENDENTE)
                        .stream().map(mapper::penalidade).toList(),
                Pagina.de(historico, mapper::emprestimo));
    }

    public Pendencias pendencias(UUID usuarioId) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(() -> ApiException.naoEncontrado("Usuário não encontrado."));
        String motivo = bloqueio.motivo(usuarioId).orElse(null);
        return new Pendencias(new UsuarioDetalhe(u.getId(), u.getNome(), u.getCpf(), u.getPerfil(), u.isAtivo()),
                motivo != null, motivo,
                emprestimos.ativosDoUsuario(usuarioId).stream().map(mapper::emprestimo).toList(),
                solicitacoes.doUsuario(usuarioId, SituacaoSolicitacao.PRONTA).stream().map(mapper::solicitacao).toList(),
                filas.doUsuario(usuarioId, SituacaoFila.AGUARDANDO).stream().map(mapper::fila).toList(),
                penalidades.findByUsuarioIdAndSituacaoOrderByCriadaEmDesc(usuarioId, SituacaoPenalidade.PENDENTE)
                        .stream().map(mapper::penalidade).toList());
    }

    public Pagina<EmprestimoDto> buscarEmprestimos(String busca, FiltroEmprestimo filtro, int pagina, int tamanho) {
        String termo = busca == null ? "" : busca.trim();
        String cpf = termo.replaceAll("\\D", "");
        boolean ativos = filtro == FiltroEmprestimo.ATIVOS || filtro == FiltroEmprestimo.ATRASADOS;
        boolean devolvidos = filtro == FiltroEmprestimo.DEVOLVIDOS;
        Instant antes = filtro == FiltroEmprestimo.ATRASADOS ? prazos.agora() : SEM_LIMITE;
        var page = emprestimos.buscar(ativos, devolvidos, antes, termo, cpf,
                Pagina.pageable(pagina, tamanho, Sort.by(Sort.Direction.ASC, "vencimento")));
        return Pagina.de(page, mapper::emprestimo);
    }

    public Pagina<SolicitacaoDto> buscarSolicitacoes(String busca, List<SituacaoSolicitacao> situacoes, int pagina,
            int tamanho) {
        String termo = busca == null ? "" : busca.trim();
        List<SituacaoSolicitacao> sit = situacoes == null || situacoes.isEmpty()
                ? List.of(SituacaoSolicitacao.PRONTA) : situacoes;
        var page = solicitacoes.buscar(sit, termo, termo.replaceAll("\\D", ""),
                Pagina.pageable(pagina, tamanho, Sort.by(Sort.Direction.ASC, "expiraEm")));
        return Pagina.de(page, mapper::solicitacao);
    }

    public Pagina<UsuarioDetalhe> buscarUsuarios(String busca, int pagina, int tamanho) {
        String termo = busca == null ? "" : busca.trim();
        var page = usuarios.buscar(termo, termo.replaceAll("\\D", ""),
                Pagina.pageable(pagina, tamanho, Sort.by("nome")));
        return Pagina.de(page, u -> new UsuarioDetalhe(u.getId(), u.getNome(), u.getCpf(), u.getPerfil(), u.isAtivo()));
    }
}
