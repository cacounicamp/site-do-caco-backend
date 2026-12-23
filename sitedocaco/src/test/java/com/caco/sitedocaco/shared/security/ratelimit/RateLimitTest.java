package com.caco.sitedocaco.shared.security.ratelimit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.rate-limit.enabled=true")
@ActiveProfiles("local")
@AutoConfigureMockMvc
@Import(RateLimitTest.LimitedController.class)
class RateLimitTest {

    @TestConfiguration
    @RestController
    static class LimitedController {
        @GetMapping("/public/limitado")
        @RateLimit(capacity = 3, refillTokens = 3, unit = TimeUnit.HOURS)
        String limited() {
            return "ok";
        }

        @GetMapping("/public/recarga-rapida")
        @RateLimit(capacity = 2, refillTokens = 1000, unit = TimeUnit.SECONDS)
        String fast() {
            return "ok";
        }
    }

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("limits.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;
    @Autowired RateLimitInterceptor interceptor;

    @Test
    void resgateDeCodigoEhLimitadoPorConta() throws Exception {
        for (int i = 0; i < 5; i++) claim("estudante").andExpect(status().isNotFound());

        claim("estudante").andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.message").isNotEmpty());
        claim("editor").andExpect(status().isNotFound());
    }

    @Test
    void anonimosSaoLimitadosPorIpMesmoTrocandoOCabecalho() throws Exception {
        for (int i = 0; i < 3; i++) from("10.0.0.1", "1.1.1." + i).andExpect(status().isOk());

        from("10.0.0.1", "1.1.1.99").andExpect(status().isTooManyRequests());
        from("10.0.0.2", "1.1.1.99").andExpect(status().isOk());
    }

    @Test
    void contadoresOciososSaemDaMemoria() throws Exception {
        from("10.0.0.3", "x").andExpect(status().isOk()); // recarrega em horas: fica
        int before = interceptor.bucketCount();
        mvc.perform(get("/public/recarga-rapida")).andExpect(status().isOk());
        assertThat(interceptor.bucketCount()).isEqualTo(before + 1);

        Thread.sleep(50);
        interceptor.discardIdleBuckets();

        assertThat(interceptor.bucketCount()).isEqualTo(before);
    }

    private ResultActions claim(String alias) throws Exception {
        return mvc.perform(post("/user/stickers/claim").with(user(alias + "@dac.unicamp.br").roles("STUDENT"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"NAOEXISTE2\"}"));
    }

    private ResultActions from(String ip, String forwardedFor) throws Exception {
        return mvc.perform(get("/public/limitado").header("X-Forwarded-For", forwardedFor).with(request -> {
            request.setRemoteAddr(ip);
            return request;
        }));
    }
}
