package com.ifbiblioteca.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import com.ifbiblioteca.demo.circulacao.AvisoService;
import com.ifbiblioteca.demo.circulacao.CirculacaoService;
import com.jayway.jsonpath.JsonPath;

class CirculacaoTest extends ApiTestBase {

    @Autowired
    CirculacaoService circulacao;
    @Autowired
    AvisoService avisos;

    private String situacaoExemplar(String tombo) {
        return jdbc.queryForObject("SELECT situacao FROM exemplar WHERE tombo = ?", String.class, tombo);
    }

    @Test
    void fluxoCompletoSolicitarRetirarRenovarDevolver() throws Exception {
        long livro = criarLivro("Dom Casmurro", "DC", 1);

        mvc.perform(get("/livros").param("q", "casmurro").param("disponivel", "true").with(aluno()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].disponiveis").value(1));

        long sol = solicitar(livro, aluno());
        assertThat(situacaoExemplar("DC-1")).isEqualTo("RESERVADO");
        mvc.perform(get("/meus/emprestimos").with(aluno())).andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitacoes[0].id").value(sol))
                .andExpect(jsonPath("$.solicitacoes[0].tombo").value("DC-1"));
        mvc.perform(get("/livros/" + livro).with(aluno())).andExpect(jsonPath("$.disponiveis").value(0));

        long emp = retirar("DC-1");
        assertThat(situacaoExemplar("DC-1")).isEqualTo("EMPRESTADO");
        Instant venc = jdbc.queryForObject("SELECT vencimento FROM emprestimo WHERE id = ?", Timestamp.class, emp).toInstant();
        var zona = ZoneId.of("America/Sao_Paulo");
        assertThat(venc.atZone(zona).toLocalTime()).isEqualTo(LocalTime.of(18, 0));
        assertThat(venc.atZone(zona).toLocalDate()).isEqualTo(Instant.now().atZone(zona).toLocalDate().plusDays(7));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria WHERE acao = 'RETIRADA'", Integer.class)).isEqualTo(1);

        // renovacao: limite de 2 para ALUNO
        postJson("/emprestimos/" + emp + "/renovacao", "", aluno(), 200);
        postJson("/emprestimos/" + emp + "/renovacao", "", aluno(), 200);
        String r = postJson("/emprestimos/" + emp + "/renovacao", "", aluno(), 409);
        assertThat(r).contains("Limite de 2 renovações");
        // outro leitor nao renova emprestimo alheio
        postJson("/emprestimos/" + emp + "/renovacao", "", aluno2(), 403);

        String dev = postJson("/balcao/devolucoes", "{\"tombo\":\"DC-1\",\"estadoConservacao\":\"BOM\"}", servidor(), 200);
        assertThat((Integer) JsonPath.read(dev, "$.diasAtraso")).isZero();
        assertThat(situacaoExemplar("DC-1")).isEqualTo("DISPONIVEL");
        mvc.perform(get("/meus/emprestimos").with(aluno()))
                .andExpect(jsonPath("$.ativos.length()").value(0))
                .andExpect(jsonPath("$.historico.totalElementos").value(1));
    }

    @Test
    void renovacaoNegadaComFilaEDevolucaoAtendeAFila() throws Exception {
        long livro = criarLivro("Iracema", "IR", 1);
        solicitar(livro, aluno());
        long emp = retirar("IR-1");

        // sem exemplar disponivel: aluno2 nao consegue solicitar, entra na fila
        postJson("/solicitacoes", "{\"livroId\":" + livro + "}", aluno2(), 409);
        String fila = postJson("/livros/" + livro + "/fila", "", aluno2(), 201);
        assertThat((Integer) JsonPath.read(fila, "$.posicao")).isEqualTo(1);

        String r = postJson("/emprestimos/" + emp + "/renovacao", "", aluno(), 409);
        assertThat(r).contains("fila de espera");

        String dev = postJson("/balcao/devolucoes", "{\"tombo\":\"IR-1\"}", servidor(), 200);
        assertThat((Boolean) JsonPath.read(dev, "$.reservadoParaFila")).isTrue();
        assertThat(situacaoExemplar("IR-1")).isEqualTo("RESERVADO");
        mvc.perform(get("/meus/emprestimos").with(aluno2()))
                .andExpect(jsonPath("$.solicitacoes[0].origem").value("FILA"))
                .andExpect(jsonPath("$.fila.length()").value(0));
        mvc.perform(get("/meus/notificacoes").with(aluno2()))
                .andExpect(jsonPath("$.notificacoes.conteudo[0].tipo").value("RESERVA_PRONTA"));
    }

    @Test
    void limiteDeEmprestimosSimultaneos() throws Exception {
        for (int i = 1; i <= 4; i++) {
            long livro = criarLivro("Livro " + i, "L" + i, 1);
            if (i <= 3) {
                solicitar(livro, aluno());
            } else {
                String r = postJson("/solicitacoes", "{\"livroId\":" + livro + "}", aluno(), 409);
                assertThat(r).contains("Limite de 3");
            }
        }
    }

    @Test
    void reservaNaoRetiradaExpiraSozinha() throws Exception {
        long livro = criarLivro("O Cortiço", "OC", 1);
        long sol = solicitar(livro, aluno());
        assertThat(circulacao.expirarReservasVencidas()).isZero();

        jdbc.update("UPDATE solicitacao SET expira_em = ? WHERE id = ?",
                Timestamp.from(Instant.now().minus(1, ChronoUnit.MINUTES)), sol);
        assertThat(circulacao.expirarReservasVencidas()).isEqualTo(1);
        assertThat(circulacao.expirarReservasVencidas()).isZero(); // idempotente
        assertThat(jdbc.queryForObject("SELECT situacao FROM solicitacao WHERE id = ?", String.class, sol))
                .isEqualTo("EXPIRADA");
        assertThat(situacaoExemplar("OC-1")).isEqualTo("DISPONIVEL");
    }

    @Test
    void atrasoBloqueiaEGeraMultaQuitadaNoBalcao() throws Exception {
        jdbc.update("UPDATE politica SET tipo_penalidade = 'MULTA', multa_diaria = 1.50 WHERE perfil = 'ALUNO'");
        long livro = criarLivro("Memórias Póstumas", "MP", 1);
        long outro = criarLivro("Senhora", "SE", 1);
        solicitar(livro, aluno());
        long emp = retirar("MP-1");
        jdbc.update("UPDATE emprestimo SET vencimento = ? WHERE id = ?",
                Timestamp.from(Instant.now().minus(3, ChronoUnit.DAYS)), emp);

        assertThat(postJson("/emprestimos/" + emp + "/renovacao", "", aluno(), 409)).contains("atraso");
        assertThat(postJson("/solicitacoes", "{\"livroId\":" + outro + "}", aluno(), 409)).contains("atraso");
        assertThat(avisos.gerarAvisos()).isEqualTo(1);
        assertThat(avisos.gerarAvisos()).isZero();

        String dev = postJson("/balcao/devolucoes", "{\"tombo\":\"MP-1\"}", servidor(), 200);
        assertThat((Integer) JsonPath.read(dev, "$.diasAtraso")).isEqualTo(3);
        assertThat(((Number) JsonPath.read(dev, "$.penalidade.valor")).doubleValue()).isEqualTo(4.5);
        long pen = ((Number) JsonPath.read(dev, "$.penalidade.id")).longValue();

        assertThat(postJson("/solicitacoes", "{\"livroId\":" + outro + "}", aluno(), 409)).contains("multa");
        mvc.perform(get("/usuarios/" + alunoId + "/pendencias").with(servidor()))
                .andExpect(jsonPath("$.bloqueado").value(true))
                .andExpect(jsonPath("$.penalidades[0].id").value(pen));

        mvc.perform(patch("/penalidades/" + pen).with(servidor()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"acao\":\"QUITAR\"}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/penalidades/" + pen).with(servidor()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"acao\":\"QUITAR\",\"justificativa\":\"Pago no balcão\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("QUITADA"));
        solicitar(outro, aluno());
    }

    @Test
    void suspensaoBloqueiaAteADataFinal() throws Exception {
        jdbc.update("UPDATE politica SET tipo_penalidade = 'SUSPENSAO', dias_suspensao_por_dia_atraso = 2 WHERE perfil = 'ALUNO'");
        long livro = criarLivro("A Moreninha", "AM", 1);
        solicitar(livro, aluno());
        long emp = retirar("AM-1");
        jdbc.update("UPDATE emprestimo SET vencimento = ? WHERE id = ?",
                Timestamp.from(Instant.now().minus(2, ChronoUnit.DAYS)), emp);
        String dev = postJson("/balcao/devolucoes", "{\"tombo\":\"AM-1\"}", servidor(), 200);
        assertThat((String) JsonPath.read(dev, "$.penalidade.tipo")).isEqualTo("SUSPENSAO");
        assertThat(postJson("/solicitacoes", "{\"livroId\":" + livro + "}", aluno(), 409)).contains("Suspensão vigente");
    }

    @Test
    void cancelamentoPeloDonoLiberaExemplarEOutroLeitorRecebe403() throws Exception {
        long livro = criarLivro("Vidas Secas", "VS", 1);
        long sol = solicitar(livro, aluno());
        mvc.perform(delete("/solicitacoes/" + sol).with(aluno2())).andExpect(status().isForbidden());
        mvc.perform(delete("/solicitacoes/" + sol).with(aluno())).andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CANCELADA"));
        assertThat(situacaoExemplar("VS-1")).isEqualTo("DISPONIVEL");
        mvc.perform(delete("/solicitacoes/" + sol).with(aluno())).andExpect(status().isConflict());
    }

    @Test
    void emprestimoDiretoNoBalcaoEExemplarEmprestadoNaoEhBaixado() throws Exception {
        long livro = criarLivro("Macunaíma", "MA", 1);
        mvc.perform(get("/livros").with(aluno())).andExpect(status().isOk()); // cria espelho do aluno
        postJson("/balcao/emprestimos", "{\"tombo\":\"MA-1\",\"usuarioId\":\"" + alunoId + "\"}", servidor(), 201);
        long exemplarId = jdbc.queryForObject("SELECT id FROM exemplar WHERE tombo = 'MA-1'", Long.class);
        mvc.perform(delete("/exemplares/" + exemplarId).with(servidor())).andExpect(status().isConflict());
        mvc.perform(delete("/livros/" + livro).with(servidor())).andExpect(status().isConflict());
        mvc.perform(get("/emprestimos").param("busca", "ana").with(servidor()))
                .andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(get("/emprestimos").param("busca", "111.111").with(servidor()))
                .andExpect(jsonPath("$.totalElementos").value(1));
    }

    @Test
    void solicitacoesSimultaneasDoMesmoExemplarSoUmaEhAceita() throws Exception {
        long livro = criarLivro("Grande Sertão", "GS", 1);
        // garante o espelho dos dois usuarios antes da disputa
        mvc.perform(get("/livros").with(aluno())).andExpect(status().isOk());
        mvc.perform(get("/livros").with(aluno2())).andExpect(status().isOk());

        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (var quem : List.of(aluno(), aluno2())) {
            Callable<Integer> c = () -> {
                largada.await();
                return mvc.perform(post("/solicitacoes").with(quem).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livroId\":" + livro + "}")).andReturn().getResponse().getStatus();
            };
            resultados.add(pool.submit(c));
        }
        largada.countDown();
        List<Integer> status = new ArrayList<>();
        for (Future<Integer> f : resultados) {
            status.add(f.get());
        }
        pool.shutdown();
        assertThat(status).containsExactlyInAnyOrder(201, 409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM solicitacao", Integer.class)).isEqualTo(1);
    }

    @Test
    void manutencaoEHistoricoDoExemplar() throws Exception {
        criarLivro("Quincas Borba", "QB", 1);
        long id = jdbc.queryForObject("SELECT id FROM exemplar WHERE tombo = 'QB-1'", Long.class);
        mvc.perform(patch("/exemplares/" + id + "/situacao").with(servidor()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"situacao\":\"MANUTENCAO\",\"motivo\":\"Lombada solta\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("MANUTENCAO"));
        mvc.perform(get("/exemplares/" + id + "/historico").with(servidor()))
                .andExpect(jsonPath("$[0].nova").value("MANUTENCAO"))
                .andExpect(jsonPath("$[1].nova").value("DISPONIVEL"));
    }

    @Test
    void dashboardERelatorioCsv() throws Exception {
        long livro = criarLivro("Capitães da Areia", "CA", 2);
        solicitar(livro, aluno());
        retirar("CA-1");
        mvc.perform(get("/dashboard").with(servidor())).andExpect(status().isOk())
                .andExpect(jsonPath("$.emprestimosAtivos").value(1))
                .andExpect(jsonPath("$.retiradosHoje").value(1));
        String csv = mvc.perform(get("/relatorios/mais-emprestados").param("formato", "csv").with(servidor()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(csv).contains("titulo").contains("Capitães da Areia");
        mvc.perform(get("/relatorios/acervo-por-categoria").with(servidor()))
                .andExpect(jsonPath("$.linhas[0].exemplares").value(2));
    }
}
