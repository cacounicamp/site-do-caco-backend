package com.caco.sitedocaco.shared.config.local;

import com.caco.sitedocaco.features.home.repository.BannerRepository;
import com.caco.sitedocaco.features.users.repository.UserRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Garante que o ambiente de desenvolvimento sobe do zero: se uma entidade mudar e o seed quebrar, falha aqui. */
@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class LocalProfileTest {

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("local.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired BannerRepository banners;

    @Test
    void startsSeededAndServesPublicPages() throws Exception {
        assertThat(users.count()).isEqualTo(LocalUser.values().length);

        for (String path : new String[]{
                "/public/home", "/public/bulletins", "/public/bulletins/informe-exemplo-1",
                "/public/events/upcoming", "/public/events/past", "/public/events/slug/churrasco-exemplo",
                "/public/exams", "/public/exams/subjects", "/public/exams/professors", "/public/exams/types",
                "/public/stickers", "/public/forms/formulario-exemplo", "/v3/api-docs"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }

        // O arquivo salvo pelo armazenamento local precisa ser acessível pela URL gravada no banco.
        String url = banners.findAll().getFirst().getImageUrl();
        mvc.perform(get(url.substring(url.indexOf("/public/files/")))).andExpect(status().isOk());
    }
}
