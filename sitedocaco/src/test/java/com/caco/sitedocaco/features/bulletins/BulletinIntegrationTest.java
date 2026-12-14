package com.caco.sitedocaco.features.bulletins;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.file.Path;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class BulletinIntegrationTest {

    private static final RequestPostProcessor EDITOR = user("editor@dac.unicamp.br").roles("EDITOR");

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("bulletins.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;

    @Test
    void createsAndUpdatesBulletins() throws Exception {
        String created = mvc.perform(multipart("/editor/bulletins").with(EDITOR)
                        .param("title", "Edital")
                        .param("slug", "edital")
                        .param("summary", "Resumo")
                        .param("content", "Texto"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.coverImage").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.id");

        // Campos omitidos ficam como estavam.
        mvc.perform(multipart(HttpMethod.PUT, "/editor/bulletins/" + id).with(EDITOR)
                        .param("title", "Edital novo"))
                .andExpect(status().isOk());

        mvc.perform(get("/public/bulletins/edital"))
                .andExpect(jsonPath("$.title").value("Edital novo"))
                .andExpect(jsonPath("$.content").value("Texto"));
    }
}
