package com.caco.sitedocaco.shared.config.local.auth;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/**
 * "Google falso" do desenvolvimento: no lugar da tela do Google, pergunta com qual usuário entrar.
 * O "code" e o "access_token" são simplesmente o apelido escolhido, e o e-mail é apelido@dac.unicamp.br.
 */
@RestController
@Profile("local")
@RequestMapping("/dev/oauth")
@Hidden // é só o login de desenvolvimento: fica fora do documento OpenAPI
public class LocalOAuthController {

    @GetMapping(value = "/authorize", produces = "text/html;charset=UTF-8")
    public String authorize(@RequestParam("redirect_uri") String redirectUri, @RequestParam String state) {
        StringBuilder page = new StringBuilder("""
                <!doctype html><html lang="pt-BR"><meta charset="utf-8"><title>Login local</title>
                <style>body{font-family:sans-serif;max-width:22rem;margin:4rem auto}
                a{display:block;padding:.8rem;margin:.5rem 0;border:1px solid #888;border-radius:6px;text-decoration:none;color:inherit}</style>
                <h1>Entrar como</h1>""");

        for (LocalUser user : LocalUser.values()) {
            page.append(link(redirectUri, state, user.alias, user.label));
        }
        String newAlias = "novo-" + UUID.randomUUID().toString().substring(0, 8);
        page.append(link(redirectUri, state, newAlias, "Usuário novo (ainda sem formulário de perfil)"));
        return page.toString();
    }

    @PostMapping(value = "/token", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> token(@RequestParam String code) {
        return Map.of("access_token", code, "token_type", "Bearer", "expires_in", 3600);
    }

    @GetMapping(value = "/userinfo", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> userInfo(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        String alias = authorization.substring("Bearer ".length());
        return Map.of("sub", alias, "email", LocalUser.email(alias), "name", LocalUser.nameOf(alias));
    }

    private static String link(String redirectUri, String state, String alias, String label) {
        String url = redirectUri + "?code=" + URLEncoder.encode(alias, StandardCharsets.UTF_8)
                + "&state=" + URLEncoder.encode(state, StandardCharsets.UTF_8);
        return "<a href=\"" + HtmlUtils.htmlEscape(url) + "\">" + label + "</a>";
    }
}
