package com.ifbiblioteca.demo.acervo;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AcervoDtos {

    private AcervoDtos() {
    }

    public record CategoriaRequest(@NotBlank @Size(max = 120) String nome, @Size(max = 500) String descricao) {
    }

    public record CategoriaDto(Long id, String nome, String descricao) {
        public static CategoriaDto de(Categoria c) {
            return c == null ? null : new CategoriaDto(c.getId(), c.getNome(), c.getDescricao());
        }
    }

    public record LivroRequest(
            @NotBlank @Size(max = 300) String titulo,
            @NotBlank @Size(max = 500) String autores,
            @Size(max = 200) String editora,
            @Min(0) @Max(9999) Integer ano,
            @Size(max = 20) String isbn,
            Long categoriaId,
            @Size(max = 500) String capaUrl,
            @Size(max = 4000) String sinopse) {
    }

    public record LivroResumo(Long id, String titulo, String autores, String editora, Integer ano, String isbn,
            CategoriaDto categoria, String capaUrl, boolean ativo, long exemplares, long disponiveis) {
    }

    public record LivroFicha(Long id, String titulo, String autores, String editora, Integer ano, String isbn,
            CategoriaDto categoria, String capaUrl, String sinopse, boolean ativo, long exemplares,
            long disponiveis, Instant previsaoDevolucao, long filaEspera, List<ExemplarDto> listaExemplares) {
    }

    public record ExemplarRequest(
            @NotNull Long livroId,
            @NotBlank @Size(max = 50) String tombo,
            @Size(max = 100) String localizacao,
            EstadoConservacao estadoConservacao) {
    }

    public record ExemplarUpdate(@Size(max = 100) String localizacao, EstadoConservacao estadoConservacao) {
    }

    public record SituacaoRequest(@NotNull SituacaoExemplar situacao, @Size(max = 500) String motivo) {
    }

    public record ExemplarDto(Long id, Long livroId, String tombo, String localizacao,
            EstadoConservacao estadoConservacao, SituacaoExemplar situacao, boolean ativo) {
        public static ExemplarDto de(Exemplar e) {
            return new ExemplarDto(e.getId(), e.getLivro().getId(), e.getTombo(), e.getLocalizacao(),
                    e.getEstadoConservacao(), e.getSituacao(), e.isAtivo());
        }
    }

    public record HistoricoDto(SituacaoExemplar anterior, SituacaoExemplar nova, String motivo, UUID usuarioId,
            Instant quando) {
        public static HistoricoDto de(ExemplarHistorico h) {
            return new HistoricoDto(h.getSituacaoAnterior(), h.getSituacaoNova(), h.getMotivo(), h.getUsuarioId(),
                    h.getQuando());
        }
    }
}
