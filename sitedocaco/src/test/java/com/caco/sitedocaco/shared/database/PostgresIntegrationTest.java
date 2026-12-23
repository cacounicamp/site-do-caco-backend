package com.caco.sitedocaco.shared.database;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sobe a aplicação como em produção: PostgreSQL criado pelas migrações e conferido com as entidades
 * ({@code ddl-auto=validate}). Aqui ficam os casos que o SQLite não pega: chaves estrangeiras, restrições únicas,
 * tamanho de colunas e concorrência.
 */
@EnabledIfEnvironmentVariable(named = PostgresTestDatabase.ENABLED_BY, matches = ".+")
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext // fecha as conexões antes de o esquema ser apagado
class PostgresIntegrationTest {

    private static PostgresTestDatabase database;

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void production(DynamicPropertyRegistry registry) {
        database = new PostgresTestDatabase();
        database.configure(registry);
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @AfterAll
    static void dropSchema() {
        database.close();
    }

    @Autowired MockMvc mvc;

    @Test
    void consultasPublicasFuncionamNoPostgres() throws Exception {
        for (String path : new String[]{"/public/home", "/public/bulletins", "/public/events/upcoming", "/public/events/past",
                "/public/events/month", "/public/exams", "/public/exams/subjects", "/public/exams/years",
                "/public/exams/professors", "/public/stickers"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }
}
