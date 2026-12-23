package com.caco.sitedocaco.features.exams;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class ExamTypeIntegrationTest {

    private static final RequestPostProcessor ADMIN = user("admin@dac.unicamp.br").roles("ADMIN");

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("exam-types.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    void filtersPublicExamsByType() throws Exception {
        String types = mvc.perform(get("/public/exams/types")).andReturn().getResponse().getContentAsString();
        String p1 = JsonPath.<List<String>>read(types, "$[?(@.name == 'P1')].id").getFirst();
        String p3 = JsonPath.<List<String>>read(types, "$[?(@.name == 'P3')].id").getFirst();

        // O seed cria uma P1 e uma P2 em cada uma das duas disciplinas.
        mvc.perform(get("/public/exams").param("typeId", p1).param("size", "1"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].type.name").value("P1"));
        mvc.perform(get("/public/exams").param("typeId", p1).param("subjectCode", "mc102"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/public/exams").param("typeId", p3))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void disciplinaComMesmoCodigoEmOutraCaixaNaoSobrescreveAExistente() throws Exception {
        String before = mvc.perform(get("/admin/exams/subjects/MC102").with(ADMIN)).andReturn().getResponse().getContentAsString();

        mvc.perform(json(post("/admin/exams/subjects"), "{\"subjectCode\":\" mc102 \",\"name\":\"Outra coisa\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/admin/exams/subjects/mc102").with(ADMIN)).andExpect(content().json(before));
    }

    @Test
    void salvarProfessorieSemMudarONomeNaoAcusaRepeticao() throws Exception {
        String id = JsonPath.read(mvc.perform(json(post("/admin/professors"), "{\"name\":\"Fulane de Tal\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(json(post("/admin/professors"), "{\"name\":\"Sicrane\"}")).andExpect(status().isCreated());

        mvc.perform(json(put("/admin/professors/" + id), "{\"name\":\"Fulane de Tal\"}")).andExpect(status().isOk());
        mvc.perform(json(put("/admin/professors/" + id), "{\"name\":\"Sicrane\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void adminReordersExamTypes() throws Exception {
        String before = mvc.perform(get("/public/exams/types")).andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(before, "$[*].id");
        List<String> reversed = new java.util.ArrayList<>(ids);
        java.util.Collections.reverse(reversed);
        String reversedJson = "{\"typeIds\":[\"" + String.join("\",\"", reversed) + "\"]}";

        // Lista incompleta, repetida ou com ID desconhecido: recusada, e nada muda.
        mvc.perform(json(put("/admin/exam-types/reorder"), "{\"typeIds\":[\"" + ids.getFirst() + "\"]}"))
                .andExpect(status().isBadRequest());
        List<String> duplicated = new java.util.ArrayList<>(ids);
        duplicated.set(1, ids.getFirst());
        mvc.perform(json(put("/admin/exam-types/reorder"), "{\"typeIds\":[\"" + String.join("\",\"", duplicated) + "\"]}"))
                .andExpect(status().isBadRequest());
        List<String> unknown = new java.util.ArrayList<>(ids);
        unknown.set(0, java.util.UUID.randomUUID().toString());
        mvc.perform(json(put("/admin/exam-types/reorder"), "{\"typeIds\":[\"" + String.join("\",\"", unknown) + "\"]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(json(put("/admin/exam-types/reorder"), "{}")).andExpect(status().isBadRequest());
        mvc.perform(get("/public/exams/types")).andExpect(content().json(before, true));

        // Sem permissão de admin, não.
        mvc.perform(put("/admin/exam-types/reorder").with(user("aluno@dac.unicamp.br").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(reversedJson))
                .andExpect(status().isForbidden());

        try {
            mvc.perform(json(put("/admin/exam-types/reorder"), reversedJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(reversed.getFirst()))
                    .andExpect(jsonPath("$[0].displayOrder").value(1));
            String after = mvc.perform(get("/public/exams/types")).andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<List<String>>read(after, "$[*].id")).containsExactlyElementsOf(reversed);
            assertThat(JsonPath.<List<Integer>>read(after, "$[*].displayOrder"))
                    .containsExactlyElementsOf(java.util.stream.IntStream.rangeClosed(1, ids.size()).boxed().toList());

            // Um tipo novo continua indo para o fim.
            String created = mvc.perform(json(post("/admin/exam-types"), "{\"name\":\"Novo\"}"))
                    .andExpect(jsonPath("$.displayOrder").value(ids.size() + 1))
                    .andReturn().getResponse().getContentAsString();
            mvc.perform(delete("/admin/exam-types/" + JsonPath.<String>read(created, "$.id")).with(ADMIN));
        } finally {
            mvc.perform(json(put("/admin/exam-types/reorder"),
                    "{\"typeIds\":[\"" + String.join("\",\"", ids) + "\"]}"));
        }
    }

    @Test
    void examYearIsOptional() throws Exception {
        String types = mvc.perform(get("/public/exams/types")).andReturn().getResponse().getContentAsString();
        String p3 = JsonPath.<List<String>>read(types, "$[?(@.name == 'P3')].id").getFirst();
        String years = mvc.perform(get("/public/exams/years")).andReturn().getResponse().getContentAsString();

        String exam = mvc.perform(json(post("/admin/exams"),
                        "{\"subjectCode\":\"MC102\",\"typeId\":\"" + p3
                                + "\",\"fileUrl\":\"https://example.com/sem-ano.pdf\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String examId = JsonPath.read(exam, "$.id");
        assertThat(JsonPath.<Object>read(exam, "$.year")).isNull();

        try {
            mvc.perform(get("/public/exams/years")).andExpect(content().json(years));

            // Sem ano fica por último nas duas direções.
            for (String direction : List.of("asc", "desc")) {
                String page = mvc.perform(get("/public/exams").param("sort", "year," + direction).param("size", "100"))
                        .andReturn().getResponse().getContentAsString();
                assertThat(JsonPath.<List<String>>read(page, "$.content[*].id")).hasSizeGreaterThan(1).last().isEqualTo(examId);
            }

            mvc.perform(json(put("/admin/exams/" + examId), "{\"year\":2020}"))
                    .andExpect(jsonPath("$.year").value(2020));
            mvc.perform(json(put("/admin/exams/" + examId), "{}"))
                    .andExpect(jsonPath("$.year").value(2020));
            String cleared = mvc.perform(json(put("/admin/exams/" + examId), "{\"removeYear\":true}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<Object>read(cleared, "$.year")).isNull();
        } finally {
            mvc.perform(delete("/admin/exams/" + examId).with(ADMIN));
        }
    }

    @Test
    void examReferencesEditableType() throws Exception {
        String created = mvc.perform(json(post("/admin/exam-types"), "{\"name\":\"Lista\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayOrder").value(8)) // depois dos sete do seed
                .andReturn().getResponse().getContentAsString();
        String typeId = JsonPath.read(created, "$.id");

        mvc.perform(json(post("/admin/exam-types"), "{\"name\":\"lista\"}"))
                .andExpect(status().isBadRequest());

        String exam = mvc.perform(json(post("/admin/exams"),
                        "{\"subjectCode\":\"MC102\",\"year\":2026,\"typeId\":\"" + typeId
                                + "\",\"fileUrl\":\"https://example.com/a.pdf\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type.name").value("Lista"))
                .andReturn().getResponse().getContentAsString();
        String examId = JsonPath.read(exam, "$.id");

        // Renomear o tipo reflete na prova.
        mvc.perform(json(put("/admin/exam-types/" + typeId), "{\"name\":\"Lista de exercícios\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayOrder").value(8));
        mvc.perform(get("/admin/exams/" + examId).with(ADMIN))
                .andExpect(jsonPath("$.type.name").value("Lista de exercícios"));

        mvc.perform(delete("/admin/exam-types/" + typeId).with(ADMIN))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/admin/exams/" + examId).with(ADMIN))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/admin/exam-types/" + typeId).with(ADMIN))
                .andExpect(status().isNoContent());

        String types = mvc.perform(get("/public/exams/types"))
                .andReturn().getResponse().getContentAsString();
        List<String> names = JsonPath.read(types, "$[*].name");
        assertThat(names).containsExactly("P1", "P2", "P3", "Exame", "Testinho", "Sub", "Outros");
    }
}
