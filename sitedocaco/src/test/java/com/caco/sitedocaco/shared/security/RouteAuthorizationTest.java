package com.caco.sitedocaco.shared.security;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * As regras por URL do SecurityConfig precisam barrar sozinhas: os endpoints deste teste não têm
 * {@code @PreAuthorize} de propósito, simulando um controller novo em que alguém esqueceu a anotação.
 */
@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
@Import(RouteAuthorizationTest.UnannotatedController.class)
class RouteAuthorizationTest {

    @TestConfiguration
    @RestController
    static class UnannotatedController {
        @GetMapping({"/admin/sem-anotacao", "/editor/sem-anotacao", "/super-admin/sem-anotacao"})
        String open() {
            return "ok";
        }
    }

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("routes.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;

    @ParameterizedTest
    @CsvSource({
            "STUDENT,     /admin/sem-anotacao,       403",
            "EDITOR,      /admin/sem-anotacao,       403",
            "ADMIN,       /admin/sem-anotacao,       200",
            "SUPER_ADMIN, /admin/sem-anotacao,       200",
            "STUDENT,     /editor/sem-anotacao,      403",
            "EDITOR,      /editor/sem-anotacao,      200",
            "STUDENT,     /super-admin/sem-anotacao, 403",
            "ADMIN,       /super-admin/sem-anotacao, 403",
            "SUPER_ADMIN, /super-admin/sem-anotacao, 200",
    })
    // O e-mail é de um usuário do seed, com perfil preenchido: assim o 403 vem da regra, e não do FormRequiredFilter.
    void urlRulesApplyWithoutPreAuthorize(String role, String path, int expected) throws Exception {
        ResultActions response = mvc.perform(get(path).with(user("admin@dac.unicamp.br").roles(role)))
                .andExpect(status().is(expected));
        if (expected == 403) {
            // O corpo é escrito na própria resposta, sem passar por /error (que viraria redirect para o login).
            response.andExpect(jsonPath("$.message").value("Acesso negado: Você não tem permissão."));
        }
    }
}
