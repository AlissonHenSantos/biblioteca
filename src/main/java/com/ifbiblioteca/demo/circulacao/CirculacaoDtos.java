package com.ifbiblioteca.demo.circulacao;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.ifbiblioteca.demo.acervo.EstadoConservacao;
import com.ifbiblioteca.demo.acervo.SituacaoExemplar;
import com.ifbiblioteca.demo.comum.Pagina;
import com.ifbiblioteca.demo.politica.TipoPenalidade;
import com.ifbiblioteca.demo.usuario.Perfil;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class CirculacaoDtos {

    private CirculacaoDtos() {
    }

    public record SolicitacaoRequest(@NotNull Long livroId, Instant retiradaAte) {
    }

    public record RetiradaRequest(@NotBlank @Size(max = 50) String tombo, Long solicitacaoId) {
    }

    public record EmprestimoDiretoRequest(@NotBlank @Size(max = 50) String tombo, @NotNull UUID usuarioId) {
    }

    public record DevolucaoRequest(@NotBlank @Size(max = 50) String tombo, EstadoConservacao estadoConservacao,
            Boolean enviarParaManutencao, @Size(max = 500) String observacao) {
    }

    public enum AcaoPenalidade { QUITAR, DISPENSAR }

    public record PenalidadeAcaoRequest(@NotNull AcaoPenalidade acao, @NotBlank @Size(max = 500) String justificativa) {
    }

    public record UsuarioResumo(UUID id, String nome) {
    }

    public record UsuarioDetalhe(UUID id, String nome, String cpf, Perfil perfil, boolean ativo) {
    }

    public record SolicitacaoDto(Long id, UsuarioResumo usuario, Long livroId, String titulo, String tombo,
            String localizacao, OrigemSolicitacao origem, SituacaoSolicitacao situacao, Instant criadaEm,
            Instant expiraEm) {
    }

    public record EmprestimoDto(Long id, UsuarioResumo usuario, Long livroId, String titulo, String tombo,
            Instant retiradaEm, Instant vencimento, Instant devolvidoEm, int renovacoes, boolean atrasado,
            long diasAtraso) {
    }

    public record FilaDto(Long id, Long livroId, String titulo, SituacaoFila situacao, Instant entradaEm,
            long posicao) {
    }

    public record PenalidadeDto(Long id, Long emprestimoId, TipoPenalidade tipo, int diasAtraso, BigDecimal valor,
            Instant suspensaoAte, SituacaoPenalidade situacao, String justificativa, Instant criadaEm,
            Instant resolvidaEm) {
    }

    public record DevolucaoResposta(EmprestimoDto emprestimo, long diasAtraso, PenalidadeDto penalidade,
            SituacaoExemplar situacaoExemplar, boolean reservadoParaFila) {
    }

    public record PoliticaResumo(int maxEmprestimos, int prazoDias, int maxRenovacoes, int janelaRetiradaHoras) {
    }

    public record MeusEmprestimos(boolean bloqueado, String motivoBloqueio, PoliticaResumo politica,
            List<EmprestimoDto> ativos, List<SolicitacaoDto> solicitacoes, List<FilaDto> fila,
            List<PenalidadeDto> penalidades, Pagina<EmprestimoDto> historico) {
    }

    public record Pendencias(UsuarioDetalhe usuario, boolean bloqueado, String motivoBloqueio,
            List<EmprestimoDto> emprestimosAtivos, List<SolicitacaoDto> solicitacoes, List<FilaDto> fila,
            List<PenalidadeDto> penalidades) {
    }
}
