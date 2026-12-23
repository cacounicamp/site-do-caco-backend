package com.caco.sitedocaco.features.events;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.file.Path;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class EventIntegrationTest {

    private static final RequestPostProcessor ADMIN = user("admin@dac.unicamp.br").roles("ADMIN");
    private static final RequestPostProcessor STUDENT = user("estudante@dac.unicamp.br").roles("STUDENT");

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("events.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;

    @Test
    void mudarSoUmaDasDatasNaoDeixaOEventoTerminarAntesDeComecar() throws Exception {
        String id = create("datas");

        update(id, "startDate", "2030-01-02T10:00:00").andExpect(status().isBadRequest());
        update(id, "endDate", "2029-12-31T10:00:00").andExpect(status().isBadRequest());
        update(id, "endDate", "2030-01-01T23:00:00").andExpect(status().isOk());
    }

    @Test
    void slugRepetidoEhRecusadoComMensagem() throws Exception {
        create("repetido");
        String other = create("outro");

        createWithSlug("repetido").andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Já existe um evento com este slug: repetido"));
        update(other, "slug", "repetido").andExpect(status().isBadRequest());
        update(other, "slug", "outro").andExpect(status().isOk()); // o próprio slug não conta
    }

    @Test
    void participacaoApareceNoEventoPorIdEPorSlug() throws Exception {
        String id = create("participacao");
        participate(id, "INTERESTED").andExpect(status().isOk());
        participate(id, "GOING").andExpect(status().isOk());
        mvc.perform(post("/private/user/events/" + id + "/save").with(STUDENT).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        for (String path : new String[]{"/public/events/" + id, "/public/events/slug/participacao"}) {
            mvc.perform(get(path).with(STUDENT)).andExpect(jsonPath("$.userParticipationStatus").value("GOING"));
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.userParticipationStatus").isEmpty());
        }
    }

    private String create(String slug) throws Exception {
        return JsonPath.read(createWithSlug(slug).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions createWithSlug(String slug) throws Exception {
        return mvc.perform(multipart("/admin/events").with(ADMIN)
                .param("title", slug).param("slug", slug).param("description", "teste").param("importance", "MINOR")
                .param("startDate", "2030-01-01T10:00:00").param("endDate", "2030-01-01T12:00:00"));
    }

    private ResultActions update(String id, String field, String value) throws Exception {
        return mvc.perform(multipart(HttpMethod.PUT, "/admin/events/" + id).with(ADMIN).param(field, value));
    }

    private ResultActions participate(String id, String status) throws Exception {
        return mvc.perform(post("/private/user/events/" + id + "/save").with(STUDENT)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + status + "\"}"));
    }
}
