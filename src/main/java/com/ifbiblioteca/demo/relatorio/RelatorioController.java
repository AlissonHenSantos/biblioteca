package com.ifbiblioteca.demo.relatorio;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ifbiblioteca.demo.acervo.ExemplarRepository;
import com.ifbiblioteca.demo.circulacao.EmprestimoRepository;
import com.ifbiblioteca.demo.circulacao.FilaRepository;
import com.ifbiblioteca.demo.circulacao.PenalidadeRepository;
import com.ifbiblioteca.demo.circulacao.PrazoService;
import com.ifbiblioteca.demo.circulacao.SituacaoFila;
import com.ifbiblioteca.demo.circulacao.SituacaoPenalidade;
import com.ifbiblioteca.demo.circulacao.SituacaoSolicitacao;
import com.ifbiblioteca.demo.circulacao.SolicitacaoRepository;
import com.ifbiblioteca.demo.comum.ApiException;

import jakarta.persistence.EntityManager;

/** RF25 (dashboard) e RF26 (relatorios com exportacao CSV). */
@RestController
@Transactional(readOnly = true)
public class RelatorioController {

    private final EmprestimoRepository emprestimos;
    private final SolicitacaoRepository solicitacoes;
    private final FilaRepository filas;
    private final PenalidadeRepository penalidades;
    private final ExemplarRepository exemplares;
    private final PrazoService prazos;
    private final EntityManager em;

    public RelatorioController(EmprestimoRepository emprestimos, SolicitacaoRepository solicitacoes,
            FilaRepository filas, PenalidadeRepository penalidades, ExemplarRepository exemplares,
            PrazoService prazos, EntityManager em) {
        this.emprestimos = emprestimos;
        this.solicitacoes = solicitacoes;
        this.filas = filas;
        this.penalidades = penalidades;
        this.exemplares = exemplares;
        this.prazos = prazos;
        this.em = em;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        Instant agora = prazos.agora();
        LocalDate hoje = prazos.hoje();
        Instant ini = prazos.inicioDoDia(hoje);
        Instant fim = prazos.inicioDoDia(hoje.plusDays(1));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("emprestimosAtivos", emprestimos.countByDevolvidoEmIsNull());
        m.put("atrasados", emprestimos.contarAtrasados(agora));
        m.put("vencemHoje", emprestimos.contarAtivosVencendoEntre(ini, fim));
        m.put("retiradosHoje", emprestimos.contarRetiradosEntre(ini, fim));
        m.put("devolvidosHoje", emprestimos.contarDevolvidosEntre(ini, fim));
        m.put("reservasProntas", solicitacoes.countBySituacao(SituacaoSolicitacao.PRONTA));
        m.put("reservasVencendoEm24h", solicitacoes.prontasExpirandoAntes(agora.plus(Duration.ofHours(24))));
        m.put("filaAguardando", filas.countBySituacao(SituacaoFila.AGUARDANDO));
        m.put("penalidadesPendentes", penalidades.countBySituacao(SituacaoPenalidade.PENDENTE));
        m.put("geradoEm", agora);
        return m;
    }

    @GetMapping("/relatorios/{tipo}")
    public ResponseEntity<?> relatorio(@PathVariable String tipo,
            @RequestParam(required = false) LocalDate de, @RequestParam(required = false) LocalDate ate,
            @RequestParam(defaultValue = "20") int limite, @RequestParam(defaultValue = "json") String formato) {
        LocalDate fimDia = ate != null ? ate : prazos.hoje();
        LocalDate iniDia = de != null ? de : fimDia.minusDays(30);
        if (iniDia.isAfter(fimDia)) {
            throw ApiException.invalido("Período inválido: 'de' deve ser anterior a 'ate'.");
        }
        Instant ini = prazos.inicioDoDia(iniDia);
        Instant fim = prazos.inicioDoDia(fimDia.plusDays(1));
        List<Map<String, Object>> linhas = switch (tipo) {
            case "mais-emprestados" -> maisEmprestados(ini, fim, limite);
            case "atrasos" -> atrasos(ini, fim);
            case "acervo-por-categoria" -> acervoPorCategoria();
            default -> throw ApiException.naoEncontrado(
                    "Relatório desconhecido. Use: mais-emprestados, atrasos, acervo-por-categoria.");
        };
        if ("csv".equalsIgnoreCase(formato)) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + tipo + ".csv\"")
                    .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                    .body(csv(linhas));
        }
        return ResponseEntity.ok(Map.of("tipo", tipo, "de", iniDia, "ate", fimDia, "linhas", linhas));
    }

    private List<Map<String, Object>> maisEmprestados(Instant ini, Instant fim, int limite) {
        int n = Math.min(100, Math.max(1, limite));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] r : emprestimos.maisEmprestados(ini, fim, PageRequest.of(0, n))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("livroId", r[0]);
            m.put("titulo", r[1]);
            m.put("autores", r[2]);
            m.put("emprestimos", r[3]);
            out.add(m);
        }
        return out;
    }

    private List<Map<String, Object>> atrasos(Instant ini, Instant fim) {
        Instant agora = prazos.agora();
        return emprestimos.atrasosNoPeriodo(ini, fim, agora).stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("emprestimoId", e.getId());
            m.put("usuarioId", e.getUsuario().getId());
            m.put("nome", e.getUsuario().getNome());
            m.put("titulo", e.getExemplar().getLivro().getTitulo());
            m.put("tombo", e.getExemplar().getTombo());
            m.put("vencimento", e.getVencimento());
            m.put("devolvidoEm", e.getDevolvidoEm());
            m.put("diasAtraso", prazos.diasAtraso(e.getVencimento(), e.getDevolvidoEm() != null ? e.getDevolvidoEm() : agora));
            return m;
        }).toList();
    }

    private List<Map<String, Object>> acervoPorCategoria() {
        List<Object[]> rows = em.createQuery("""
                select coalesce(c.nome, '(sem categoria)'), count(distinct l.id), count(x.id),
                       sum(case when x.situacao = com.ifbiblioteca.demo.acervo.SituacaoExemplar.DISPONIVEL then 1 else 0 end)
                from Livro l left join l.categoria c left join Exemplar x on x.livro = l and x.ativo = true
                where l.ativo = true
                group by c.nome order by c.nome
                """, Object[].class).getResultList();
        return rows.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("categoria", r[0]);
            m.put("livros", r[1]);
            m.put("exemplares", r[2]);
            m.put("disponiveis", r[3] == null ? 0 : r[3]);
            return m;
        }).toList();
    }

    static String csv(List<Map<String, Object>> linhas) {
        if (linhas.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder("\uFEFF"); // BOM para o Excel abrir acentos corretamente
        sb.append(String.join(";", linhas.get(0).keySet())).append("\r\n");
        for (Map<String, Object> l : linhas) {
            sb.append(l.values().stream().map(RelatorioController::celula).collect(Collectors.joining(";")))
                    .append("\r\n");
        }
        return sb.toString();
    }

    private static String celula(Object v) {
        if (v == null) {
            return "";
        }
        String s = v.toString();
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s; // evita injecao de formula em planilhas
        }
        if (s.contains(";") || s.contains("\"") || s.contains("\n")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
