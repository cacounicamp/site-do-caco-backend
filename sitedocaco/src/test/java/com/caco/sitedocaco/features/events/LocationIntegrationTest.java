package com.caco.sitedocaco.features.events;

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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.file.Path;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class LocationIntegrationTest {

    private static final RequestPostProcessor ADMIN = user("admin@dac.unicamp.br").roles("ADMIN");

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("locations.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;

    @Test
    void eventReferencesLocation() throws Exception {
        String created = mvc.perform(post("/admin/locations").with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Auditório\",\"address\":\"Rua Um, 10\",\"locationUrl\":\"https://maps.example/a\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String locationId = JsonPath.read(created, "$.id");

        String event = mvc.perform(multipart("/admin/events").with(ADMIN)
                        .param("title", "Palestra")
                        .param("slug", "palestra")
                        .param("description", "Descrição")
                        .param("startDate", "2030-01-01T10:00:00")
                        .param("endDate", "2030-01-01T12:00:00")
                        .param("type", "CACO")
                        .param("importance", "MINOR")
                        .param("locationId", locationId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.location.id").value(locationId))
                .andExpect(jsonPath("$.location.address").value("Rua Um, 10"))
                .andExpect(jsonPath("$.location.locationUrl").value("https://maps.example/a"))
                .andReturn().getResponse().getContentAsString();
        String eventId = JsonPath.read(event, "$.id");

        // Editar o local reflete no evento.
        mvc.perform(put("/admin/locations/" + locationId).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Auditório novo\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/public/events/slug/palestra"))
                .andExpect(jsonPath("$.location.name").value("Auditório novo"));

        mvc.perform(delete("/admin/locations/" + locationId).with(ADMIN))
                .andExpect(status().isBadRequest());

        mvc.perform(multipart("/admin/events/" + eventId).with(ADMIN)
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .param("removeLocation", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.location").doesNotExist());

        mvc.perform(delete("/admin/locations/" + locationId).with(ADMIN))
                .andExpect(status().isNoContent());
    }
}
