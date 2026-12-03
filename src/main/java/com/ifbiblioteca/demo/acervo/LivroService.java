package com.ifbiblioteca.demo.acervo;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifbiblioteca.demo.acervo.AcervoDtos.CategoriaDto;
import com.ifbiblioteca.demo.acervo.AcervoDtos.ExemplarDto;
import com.ifbiblioteca.demo.acervo.AcervoDtos.LivroFicha;
import com.ifbiblioteca.demo.acervo.AcervoDtos.LivroRequest;
import com.ifbiblioteca.demo.acervo.AcervoDtos.LivroResumo;
import com.ifbiblioteca.demo.auditoria.AuditoriaService;
import com.ifbiblioteca.demo.circulacao.EmprestimoRepository;
import com.ifbiblioteca.demo.circulacao.FilaRepository;
import com.ifbiblioteca.demo.circulacao.SituacaoFila;
import com.ifbiblioteca.demo.comum.ApiException;
import com.ifbiblioteca.demo.comum.Pagina;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;

@Service
public class LivroService {

    public record FiltroBusca(String q, String isbn, Long categoriaId, Boolean disponivel, boolean incluirInativos) {
    }

    private static final Map<String, String> ORDENACOES = Map.of(
            "titulo", "titulo", "autores", "autores", "ano", "ano", "recentes", "criadoEm");

    private final LivroRepository repo;
    private final CategoriaRepository categorias;
    private final ExemplarRepository exemplares;
    private final EmprestimoRepository emprestimos;
    private final FilaRepository filas;
    private final AuditoriaService auditoria;
    private final Clock clock;

    public LivroService(LivroRepository repo, CategoriaRepository categorias, ExemplarRepository exemplares,
            EmprestimoRepository emprestimos, FilaRepository filas, AuditoriaService auditoria, Clock clock) {
        this.repo = repo;
        this.categorias = categorias;
        this.exemplares = exemplares;
        this.emprestimos = emprestimos;
        this.filas = filas;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    static String normalizarIsbn(String isbn) {
        if (isbn == null) {
            return null;
        }
        String n = isbn.replaceAll("[^0-9Xx]", "").toUpperCase();
        return n.isEmpty() ? null : n;
    }

    /** RF08: busca com filtros, paginacao e ordenacao. */
    @Transactional(readOnly = true)
    public Pagina<LivroResumo> buscar(FiltroBusca f, int pagina, int tamanho, String ordenar, String direcao) {
        Specification<Livro> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (!f.incluirInativos()) {
                ps.add(cb.isTrue(root.get("ativo")));
            }
            if (f.q() != null && !f.q().isBlank()) {
                String like = "%" + f.q().trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("titulo")), like), cb.like(cb.lower(root.get("autores")), like)));
            }
            String isbn = normalizarIsbn(f.isbn());
            if (isbn != null) {
                ps.add(cb.equal(root.get("isbn"), isbn));
            }
            if (f.categoriaId() != null) {
                ps.add(cb.equal(root.get("categoria").get("id"), f.categoriaId()));
            }
            if (f.disponivel() != null) {
                Subquery<Long> sq = query.subquery(Long.class);
                var ex = sq.from(Exemplar.class);
                sq.select(ex.get("id")).where(cb.equal(ex.get("livro"), root), cb.isTrue(ex.get("ativo")),
                        cb.equal(ex.get("situacao"), SituacaoExemplar.DISPONIVEL));
                ps.add(f.disponivel() ? cb.exists(sq) : cb.not(cb.exists(sq)));
            }
            return cb.and(ps.toArray(Predicate[]::new));
        };
        String campo = ORDENACOES.getOrDefault(ordenar == null ? "titulo" : ordenar, "titulo");
        Sort.Direction dir = "desc".equalsIgnoreCase(direcao) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Page<Livro> page = repo.findAll(spec, Pagina.pageable(pagina, tamanho, Sort.by(dir, campo).and(Sort.by("id"))));

        Map<Long, long[]> contagem = contar(page.getContent().stream().map(Livro::getId).toList());
        return Pagina.de(page, l -> {
            long[] c = contagem.getOrDefault(l.getId(), new long[2]);
            return new LivroResumo(l.getId(), l.getTitulo(), l.getAutores(), l.getEditora(), l.getAno(), l.getIsbn(),
                    CategoriaDto.de(l.getCategoria()), l.getCapaUrl(), l.isAtivo(), c[0], c[1]);
        });
    }

    /** [total de exemplares em circulacao/acervo, disponiveis] por livro. */
    private Map<Long, long[]> contar(List<Long> ids) {
        Map<Long, long[]> m = new HashMap<>();
        if (ids.isEmpty()) {
            return m;
        }
        for (Object[] row : exemplares.contarPorSituacao(ids)) {
            long[] c = m.computeIfAbsent((Long) row[0], k -> new long[2]);
            long n = (Long) row[2];
            c[0] += n;
            if (row[1] == SituacaoExemplar.DISPONIVEL) {
                c[1] += n;
            }
        }
        return m;
    }

    /** RF09: ficha com exemplares, disponibilidade e previsao de devolucao. */
    @Transactional(readOnly = true)
    public LivroFicha ficha(Long id, boolean balcao) {
        Livro l = repo.findById(id).filter(x -> x.isAtivo() || balcao)
                .orElseThrow(() -> ApiException.naoEncontrado("Livro não encontrado."));
        List<ExemplarDto> lista = exemplares.findByLivroIdOrderByTombo(id).stream()
                .filter(e -> e.isAtivo() || balcao).map(ExemplarDto::de).toList();
        long[] c = contar(List.of(id)).getOrDefault(id, new long[2]);
        return new LivroFicha(l.getId(), l.getTitulo(), l.getAutores(), l.getEditora(), l.getAno(), l.getIsbn(),
                CategoriaDto.de(l.getCategoria()), l.getCapaUrl(), l.getSinopse(), l.isAtivo(), c[0], c[1],
                c[1] > 0 ? null : emprestimos.proximaDevolucao(id),
                filas.countByLivroIdAndSituacao(id, SituacaoFila.AGUARDANDO), lista);
    }

    private void aplicar(Livro l, LivroRequest r) {
        l.setTitulo(r.titulo().trim());
        l.setAutores(r.autores().trim());
        l.setEditora(r.editora());
        l.setAno(r.ano());
        l.setIsbn(normalizarIsbn(r.isbn()));
        l.setCapaUrl(r.capaUrl());
        l.setSinopse(r.sinopse());
        l.setCategoria(r.categoriaId() == null ? null : categorias.findById(r.categoriaId())
                .orElseThrow(() -> ApiException.invalido("Categoria inexistente.")));
        l.setAtualizadoEm(clock.instant());
    }

    @Transactional
    public LivroFicha criar(LivroRequest r, UUID ator) {
        Livro l = new Livro();
        aplicar(l, r);
        l.setCriadoEm(clock.instant());
        repo.save(l);
        auditoria.registrar(ator, "LIVRO_CRIADO", "livro", l.getId(), l.getTitulo());
        return ficha(l.getId(), true);
    }

    @Transactional
    public LivroFicha atualizar(Long id, LivroRequest r, UUID ator) {
        Livro l = repo.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Livro não encontrado."));
        aplicar(l, r);
        auditoria.registrar(ator, "LIVRO_EDITADO", "livro", id, l.getTitulo());
        return ficha(id, true);
    }

    /** Inativacao (exclusao logica) preservando historico. */
    @Transactional
    public void inativar(Long id, UUID ator) {
        Livro l = repo.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Livro não encontrado."));
        if (exemplares.livroTemCirculacao(id)) {
            throw ApiException.conflito("Há exemplares emprestados ou reservados deste livro.");
        }
        if (filas.countByLivroIdAndSituacao(id, SituacaoFila.AGUARDANDO) > 0) {
            throw ApiException.conflito("Há leitores na fila de espera deste livro.");
        }
        l.setAtivo(false);
        l.setAtualizadoEm(clock.instant());
        auditoria.registrar(ator, "LIVRO_INATIVADO", "livro", id, l.getTitulo());
    }

    @Transactional
    public LivroFicha reativar(Long id, UUID ator) {
        Livro l = repo.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Livro não encontrado."));
        l.setAtivo(true);
        l.setAtualizadoEm(clock.instant());
        auditoria.registrar(ator, "LIVRO_REATIVADO", "livro", id, l.getTitulo());
        return ficha(id, true);
    }
}
