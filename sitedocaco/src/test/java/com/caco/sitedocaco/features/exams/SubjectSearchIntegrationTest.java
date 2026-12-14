package com.caco.sitedocaco.features.exams;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class SubjectSearchIntegrationTest {

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("search.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;

    private List<String> search(String query) throws Exception {
        String body = mvc.perform(get("/public/exams/subjects/search").param("q", query))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body, "$[*].subjectCode");
    }

    @Test
    void searchesByCodeOrNameIgnoringAccentsAndCase() throws Exception {
        assertThat(search("mc102")).containsExactly("MC102");
        assertThat(search("mc")).containsExactly("MC102", "MC202");
        assertThat(search("PROGRAMACAO")).containsExactly("MC102"); // o nome tem "Programação"
        assertThat(search("  estrútüras ")).containsExactly("MC202");
        assertThat(search("inexistente")).isEmpty();
        assertThat(search("   ")).isEmpty();
    }
}
