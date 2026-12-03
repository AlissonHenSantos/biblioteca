package com.ifbiblioteca.demo.circulacao;

import org.springframework.stereotype.Component;

import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.EmprestimoDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.FilaDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.PenalidadeDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.SolicitacaoDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.UsuarioResumo;
import com.ifbiblioteca.demo.usuario.Usuario;

/** Converte entidades em DTOs; deve ser chamado dentro da transacao (associacoes LAZY). */
@Component
public class CirculacaoMapper {

    private final PrazoService prazos;
    private final FilaRepository filas;

    public CirculacaoMapper(PrazoService prazos, FilaRepository filas) {
        this.prazos = prazos;
        this.filas = filas;
    }

    public UsuarioResumo usuario(Usuario u) {
        return new UsuarioResumo(u.getId(), u.getNome());
    }

    public SolicitacaoDto solicitacao(Solicitacao s) {
        return new SolicitacaoDto(s.getId(), usuario(s.getUsuario()), s.getLivro().getId(), s.getLivro().getTitulo(),
                s.getExemplar().getTombo(), s.getExemplar().getLocalizacao(), s.getOrigem(), s.getSituacao(),
                s.getCriadaEm(), s.getExpiraEm());
    }

    public EmprestimoDto emprestimo(Emprestimo e) {
        var referencia = e.getDevolvidoEm() != null ? e.getDevolvidoEm() : prazos.agora();
        long dias = prazos.diasAtraso(e.getVencimento(), referencia);
        boolean atrasado = e.getDevolvidoEm() == null && dias > 0;
        var livro = e.getExemplar().getLivro();
        return new EmprestimoDto(e.getId(), usuario(e.getUsuario()), livro.getId(), livro.getTitulo(),
                e.getExemplar().getTombo(), e.getRetiradaEm(), e.getVencimento(), e.getDevolvidoEm(),
                e.getRenovacoes(), atrasado, dias);
    }

    public FilaDto fila(FilaEspera f) {
        long posicao = f.getSituacao() == SituacaoFila.AGUARDANDO
                ? filas.countByLivroIdAndSituacaoAndIdLessThan(f.getLivro().getId(), SituacaoFila.AGUARDANDO, f.getId()) + 1
                : 0;
        return new FilaDto(f.getId(), f.getLivro().getId(), f.getLivro().getTitulo(), f.getSituacao(),
                f.getEntradaEm(), posicao);
    }

    public PenalidadeDto penalidade(Penalidade p) {
        return new PenalidadeDto(p.getId(), p.getEmprestimo() == null ? null : p.getEmprestimo().getId(), p.getTipo(),
                p.getDiasAtraso(), p.getValor(), p.getSuspensaoAte(), p.getSituacao(), p.getJustificativa(),
                p.getCriadaEm(), p.getResolvidaEm());
    }
}
