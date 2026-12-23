package com.caco.sitedocaco.shared.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.file.Path;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Entrada errada é erro de quem chama (4xx, com mensagem), e não falha do servidor. */
@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class ErrorResponsesTest {

    private static final RequestPostProcessor ADMIN = user("admin@dac.unicamp.br").roles("ADMIN");

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("errors.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = {
            "/public/events/nao-e-uuid",
            "/public/events/month?year=2026&month=13",
            "/public/events/upcoming?sort=inexistente",
            "/public/exams?sort=inexistente",
            "/public/exams/subjects?sort=inexistente",
            "/public/exams?year=abc",
            "/public/exams/subjects/search", // falta q
            "/public/bulletins?size=0"
    })
    void parametroInvalidoResponde400(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void tipoDeConteudoNaoAceitoResponde415() throws Exception {
        mvc.perform(post("/admin/professors").with(ADMIN).contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void textoLongoDemaisResponde400() throws Exception {
        mvc.perform(post("/admin/professors").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + "n".repeat(256) + "\"}")).andExpect(status().isBadRequest());
        mvc.perform(multipart(HttpMethod.PUT, "/admin/events/" + UUID.randomUUID()).with(ADMIN).param("title", "t".repeat(256)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void edicaoDeInformeTambemValidaOSlug() throws Exception {
        mvc.perform(multipart(HttpMethod.PUT, "/admin/bulletins/" + UUID.randomUUID()).with(ADMIN).param("slug", "Slug Inválido"))
                .andExpect(status().isBadRequest());
    }
}
