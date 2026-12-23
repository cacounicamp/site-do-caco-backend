package com.caco.sitedocaco.features.users.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login com Google e o que acontece com tokens que não valem mais. */
@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class SessionTest {

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("session.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired CustomOAuth2UserService login;
    @Autowired JwtService jwt;
    @Value("${jwt.secret}") String secret;

    @Test
    void semTokenOuComTokenVencidoResponde401EmVezDeIrParaOGoogle() throws Exception {
        mvc.perform(get("/user/me")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").isNotEmpty());

        String expired = JWT.create().withSubject("estudante@dac.unicamp.br").withIssuer("caco-api")
                .withExpiresAt(Instant.now().minusSeconds(60)).sign(Algorithm.HMAC256(secret));
        mvc.perform(get("/user/me").header("Authorization", "Bearer " + expired)).andExpect(status().isUnauthorized());
        mvc.perform(get("/public/home").header("Authorization", "Bearer " + expired)).andExpect(status().isOk());
    }

    @Test
    void loginContinuaRedirecionandoParaOGoogle() throws Exception {
        mvc.perform(get("/oauth2/authorization/google")).andExpect(status().isFound())
                .andExpect(header().string("Location", containsString("/authorize?")));
    }

    @Test
    void tokenDeContaExcluidaValeComoAnonimo() throws Exception {
        User user = signIn("some@dac.unicamp.br", "Some");
        String token = jwt.generateToken(user);
        users.delete(user);

        mvc.perform(get("/public/home").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/user/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
    }

    @Test
    void contaSemPerfilVeAsPaginasPublicasMasPrecisaDoPerfilNoResto() throws Exception {
        String token = "Bearer " + jwt.generateToken(signIn("nova@dac.unicamp.br", "Nova"));

        mvc.perform(get("/public/home").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/user/me").header("Authorization", token))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").value("form_required"));
        mvc.perform(get("/user/profile-form").header("Authorization", token)).andExpect(status().isNotFound()); // passou do filtro
        // O mesmo com o context path de produção.
        mvc.perform(get("/api/public/home").contextPath("/api").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/api/user/profile-form").contextPath("/api").header("Authorization", token)).andExpect(status().isNotFound());
    }

    @Test
    void nomeLongoOuAusenteNaoImpedeOPrimeiroLogin() {
        assertThat(signIn("longo@dac.unicamp.br", "N".repeat(80)).getUsername()).hasSize(50);
        assertThat(signIn("a123456@dac.unicamp.br", null).getUsername()).isEqualTo("a123456");
    }

    @Test
    void emailNaoVerificadoEhRecusado() {
        assertThatThrownBy(() -> login.persistUser(new DefaultOAuth2User(List.of(),
                Map.of("email", "falso@dac.unicamp.br", "email_verified", false), "email")))
                .isInstanceOf(OAuth2AuthenticationException.class);
        assertThat(users.findByEmail("falso@dac.unicamp.br")).isEmpty();
    }

    private User signIn(String email, String name) {
        login.persistUser(new DefaultOAuth2User(List.of(),
                name == null ? Map.of("email", email) : Map.of("email", email, "name", name, "email_verified", true), "email"));
        return users.findByEmail(email).orElseThrow();
    }
}
