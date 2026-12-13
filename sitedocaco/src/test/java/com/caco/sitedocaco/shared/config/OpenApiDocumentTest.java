package com.caco.sitedocaco.shared.config;

import com.jayway.jsonpath.DocumentContext;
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

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class OpenApiDocumentTest {

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("openapi.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;

    @Test
    void describesRequirednessStatusAndAuth() throws Exception {
        DocumentContext doc = JsonPath.parse(mvc.perform(get("/v3/api-docs"))
                .andReturn().getResponse().getContentAsString());

        // Resposta: tudo presente; só o que é @Nullable aceita null.
        List<String> required = doc.read("$.components.schemas.LocationDTO.required");
        assertThat(required).containsExactlyInAnyOrder("id", "name", "address", "locationUrl");
        List<String> addressTypes = doc.read("$.components.schemas.LocationDTO.properties.address.type");
        assertThat(addressTypes).containsExactlyInAnyOrder("string", "null");
        String nameType = doc.read("$.components.schemas.LocationDTO.properties.name.type");
        assertThat(nameType).isEqualTo("string");
        String locationAlternative = doc.read("$.components.schemas.EventSummaryDTO.properties.location.anyOf[1].type");
        assertThat(locationAlternative).isEqualTo("null");

        // Campo omitido quando nulo (@JsonInclude NON_NULL) é opcional.
        Map<String, Object> answer = doc.read("$.components.schemas.AnswerDTO");
        assertThat(answer).doesNotContainKey("required");

        // Requisição: segue a validação.
        List<String> requestRequired = doc.read("$.components.schemas.SaveLocationDTO.required");
        assertThat(requestRequired).containsExactly("name");

        Map<String, Object> create = doc.read("$.paths['/admin/locations'].post");
        assertThat(create).containsEntry("operationId", "locationAdminCreate").containsKey("security");
        Map<String, Object> responses = doc.read("$.paths['/admin/locations'].post.responses");
        assertThat(responses).containsOnlyKeys("201", "default");

        Map<String, Object> upcoming = doc.read("$.paths['/public/events/upcoming'].get");
        assertThat(upcoming).doesNotContainKey("security");
        List<String> params = doc.read("$.paths['/public/events/upcoming'].get.parameters[*].name");
        assertThat(params).containsExactlyInAnyOrder("page", "size", "sort");

        Map<String, Object> paths = doc.read("$.paths");
        assertThat(paths.keySet()).noneMatch(path -> path.startsWith("/dev/"));
    }
}
