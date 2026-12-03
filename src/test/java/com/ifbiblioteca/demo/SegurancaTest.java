package com.ifbiblioteca.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;

import com.ifbiblioteca.demo.config.PerfilAuthoritiesConverter;

class SegurancaTest extends ApiTestBase {

    @Test
    void healthEhPublico() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void semTokenResponde401EmJson() throws Exception {
        mvc.perform(get("/livros"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.erro").isNotEmpty());
    }

    @Test
    void perfilViraPapel() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "RS256").subject(UUID.randomUUID().toString())
                .claims(c -> c.putAll(Map.of("perfil", "PROFESSOR"))).build();
        assertThat(new PerfilAuthoritiesConverter().convert(jwt)).extracting(Object::toString)
                .containsExactly("ROLE_PROFESSOR");
        Jwt semPerfil = Jwt.withTokenValue("t").header("alg", "RS256").subject("x").build();
        assertThat(new PerfilAuthoritiesConverter().convert(semPerfil)).isEmpty();
    }

    @Test
    void alunoEProfessorRecebem403NoBalcaoENaGestaoDoAcervo() throws Exception {
        var professor = token(UUID.randomUUID(), "Prof", "555", "PROFESSOR");
        for (var quem : new Object[] { aluno(), professor }) {
            var q = (org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor) quem;
            String r = postJson("/livros", "{\"titulo\":\"X\",\"autores\":\"Y\"}", q, 403);
            assertThat(r).contains("\"status\":403").contains("Seu perfil não tem acesso a esta ação.");
            postJson("/balcao/retiradas", "{\"tombo\":\"T\"}", q, 403);
            postJson("/balcao/devolucoes", "{\"tombo\":\"T\"}", q, 403);
            postJson("/exemplares", "{\"livroId\":1,\"tombo\":\"T\"}", q, 403);
            mvc.perform(get("/emprestimos").with(q)).andExpect(status().isForbidden());
            mvc.perform(get("/dashboard").with(q)).andExpect(status().isForbidden());
        }
    }

    @Test
    void administradorTemAsMesmasPermissoesDeServidor() throws Exception {
        postJson("/livros", "{\"titulo\":\"A\",\"autores\":\"B\"}", servidor(), 201);
        postJson("/livros", "{\"titulo\":\"C\",\"autores\":\"D\"}", admin(), 201);
        mvc.perform(get("/dashboard").with(admin())).andExpect(status().isOk());
        mvc.perform(get("/emprestimos").with(admin())).andExpect(status().isOk());
        mvc.perform(get("/politicas").with(servidor())).andExpect(status().isOk());
    }

    @Test
    void somenteAdministradorAlteraPoliticas() throws Exception {
        String body = "{\"maxEmprestimos\":4,\"prazoDias\":10,\"maxRenovacoes\":2,\"janelaRetiradaHoras\":24,"
                + "\"tipoPenalidade\":\"NENHUMA\"}";
        mvc.perform(put("/politicas/ALUNO").with(servidor()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(put("/politicas/ALUNO").with(admin()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.maxEmprestimos").value(4));
    }

    @Test
    void upsertDoUsuarioLocalPelasClaims() throws Exception {
        mvc.perform(get("/livros").with(aluno())).andExpect(status().isOk());
        var linha = jdbc.queryForMap("SELECT nome, cpf, perfil, ativo FROM usuario WHERE id = ?", alunoId);
        assertThat(linha.get("nome")).isEqualTo("Ana Aluna");
        assertThat(linha.get("cpf")).isEqualTo("11111111111");
        assertThat(linha.get("perfil")).isEqualTo("ALUNO");

        mvc.perform(get("/livros").with(token(alunoId, "Ana Souza", "111.111.111-11", "PROFESSOR")))
                .andExpect(status().isOk());
        var atualizado = jdbc.queryForMap("SELECT nome, perfil FROM usuario WHERE id = ?", alunoId);
        assertThat(atualizado.get("nome")).isEqualTo("Ana Souza");
        assertThat(atualizado.get("perfil")).isEqualTo("PROFESSOR");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM usuario", Integer.class)).isEqualTo(1);
    }

    @Test
    void tokenSemPerfilAutenticaMasNaoSolicita() throws Exception {
        var semPerfil = token(UUID.randomUUID(), "Sem Perfil", "999", null);
        mvc.perform(get("/livros").with(semPerfil)).andExpect(status().isOk());
        long livro = criarLivro("Livro", "SP", 1);
        postJson("/solicitacoes", "{\"livroId\":" + livro + "}", semPerfil, 403);
    }

    @Test
    void corsLiberaLocalhost() throws Exception {
        mvc.perform(options("/livros").header("Origin", "http://localhost:5500")
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5500"));
    }

    @Test
    void rotaInexistenteRespondeJson404() throws Exception {
        mvc.perform(get("/nao-existe").with(aluno())).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
