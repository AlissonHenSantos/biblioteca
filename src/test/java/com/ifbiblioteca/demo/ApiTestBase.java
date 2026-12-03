package com.ifbiblioteca.demo;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.ifbiblioteca.demo.config.PerfilAuthoritiesConverter;
import com.ifbiblioteca.demo.usuario.UsuarioSyncService;
import com.jayway.jsonpath.JsonPath;

/** Base dos testes: nenhum teste depende do ifsistem-auth real (JWT simulado com as claims do auth). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestBase {

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    private UsuarioSyncService usuarioSync;

    protected final UUID alunoId = UUID.randomUUID();
    protected final UUID aluno2Id = UUID.randomUUID();
    protected final UUID servidorId = UUID.randomUUID();
    protected final UUID adminId = UUID.randomUUID();

    @BeforeEach
    void limparBanco() {
        for (String t : new String[] { "notificacao", "auditoria", "penalidade", "emprestimo", "fila_espera",
                "solicitacao", "exemplar_historico", "exemplar", "livro", "categoria", "usuario" }) {
            jdbc.update("DELETE FROM " + t);
        }
        jdbc.update("UPDATE politica SET max_emprestimos = 3, prazo_dias = 7, max_renovacoes = 2, janela_retirada_horas = 48,"
                + " tipo_penalidade = 'NENHUMA', multa_diaria = NULL, dias_suspensao_por_dia_atraso = NULL WHERE perfil = 'ALUNO'");
        jdbc.update("UPDATE politica SET max_emprestimos = 5, prazo_dias = 15, max_renovacoes = 3, janela_retirada_horas = 48,"
                + " tipo_penalidade = 'NENHUMA', multa_diaria = NULL, dias_suspensao_por_dia_atraso = NULL WHERE perfil <> 'ALUNO'");
        usuarioSync.limparCache();
    }

    protected static JwtRequestPostProcessor token(UUID sub, String nome, String cpf, String perfil) {
        return jwt().jwt(j -> {
            j.subject(sub.toString()).claim("nome", nome).claim("cpf", cpf);
            if (perfil != null) {
                j.claim("perfil", perfil);
            }
        }).authorities(new PerfilAuthoritiesConverter());
    }

    protected JwtRequestPostProcessor aluno() {
        return token(alunoId, "Ana Aluna", "111.111.111-11", "ALUNO");
    }

    protected JwtRequestPostProcessor aluno2() {
        return token(aluno2Id, "Bruno Aluno", "222.222.222-22", "ALUNO");
    }

    protected JwtRequestPostProcessor servidor() {
        return token(servidorId, "Sara Servidora", "333.333.333-33", "SERVIDOR");
    }

    protected JwtRequestPostProcessor admin() {
        return token(adminId, "Adm", "444.444.444-44", "ADMINISTRADOR");
    }

    protected String postJson(String url, String body, JwtRequestPostProcessor quem, int esperado) throws Exception {
        return mvc.perform(post(url).with(quem).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(esperado)).andReturn().getResponse().getContentAsString();
    }

    /** Cria livro com n exemplares (tombos prefixo-1..n) e devolve o id do livro. */
    protected long criarLivro(String titulo, String prefixoTombo, int exemplares) throws Exception {
        String r = postJson("/livros", "{\"titulo\":\"" + titulo + "\",\"autores\":\"Autor Teste\",\"isbn\":\"978-85-0000-000-1\"}",
                servidor(), 201);
        long id = ((Number) JsonPath.read(r, "$.id")).longValue();
        for (int i = 1; i <= exemplares; i++) {
            postJson("/exemplares", "{\"livroId\":" + id + ",\"tombo\":\"" + prefixoTombo + "-" + i
                    + "\",\"localizacao\":\"Estante A\"}", servidor(), 201);
        }
        return id;
    }

    protected long solicitar(long livroId, JwtRequestPostProcessor quem) throws Exception {
        String r = postJson("/solicitacoes", "{\"livroId\":" + livroId + "}", quem, 201);
        return ((Number) JsonPath.read(r, "$.id")).longValue();
    }

    protected long retirar(String tombo) throws Exception {
        String r = postJson("/balcao/retiradas", "{\"tombo\":\"" + tombo + "\"}", servidor(), 201);
        return ((Number) JsonPath.read(r, "$.id")).longValue();
    }
}
