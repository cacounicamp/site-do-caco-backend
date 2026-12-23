package com.caco.sitedocaco.shared.config;

import jakarta.servlet.http.HttpServletResponse;
import com.caco.sitedocaco.features.users.security.FormRequiredFilter;
import com.caco.sitedocaco.features.users.security.JwtAuthenticationFilter;
import com.caco.sitedocaco.features.users.security.CustomOAuth2UserService;
import com.caco.sitedocaco.features.users.security.CustomOidcUserService;
import com.caco.sitedocaco.features.users.security.OAuth2LoginFailureHandler;
import com.caco.sitedocaco.features.users.security.OAuth2LoginSuccessHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.io.IOException;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Permite usar @PreAuthorize nos controllers
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomOAuth2UserService customOAuth2UserService;
    private final CustomOidcUserService customOidcUserService;
    private final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;
    private final OAuth2LoginFailureHandler oAuth2LoginFailureHandler;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final FormRequiredFilter formRequiredFilter;

    // Frontend URL from application.properties:
    @Value("${app.frontend.url}")
    private String frontendUrl;
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                // 1. Desabilita CSRF (API Stateless não precisa)
                .csrf(AbstractHttpConfigurer::disable)

                // 2. Configura CORS (Para o React acessar)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // 3. Define Sessão como Stateless (Não guarda JSESSIONID)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // 4. Regras de Autorização de URL
                .authorizeHttpRequests(auth -> auth
                        // Rotas Públicas
                        .requestMatchers("/public/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll() // Docs

                        // Os caminhos aqui não levam o /api: ele é o context path e já foi removido quando a regra é avaliada.
                        // Estas regras valem mesmo que um controller esqueça o @PreAuthorize (ver RouteAuthorizationTest).

                        // Rotas Admin (Super Admin também tem acesso)
                        .requestMatchers("/admin/**").hasAnyRole("ADMIN", "SUPER_ADMIN")

                        // Rotas Editor (também acessíveis por Admin e Super Admin)
                        .requestMatchers("/editor/**").hasAnyRole("EDITOR", "ADMIN", "SUPER_ADMIN")

                        // Rotas Super Admin
                        .requestMatchers("/super-admin/**").hasRole("SUPER_ADMIN")

                        .anyRequest().authenticated()
                )
                // Negado por uma regra de URL: responde o mesmo 403 em JSON do GlobalExceptionHandler. Sem isto, o
                // Spring despacharia para /error, que cairia no redirect para o login do Google.
                .exceptionHandling(exceptions -> exceptions
                        .accessDeniedHandler((request, response, denied) -> writeError(response,
                                HttpServletResponse.SC_FORBIDDEN, "Forbidden", "Acesso negado: Você não tem permissão."))
                        // Sem token, ou com um vencido: 401. O padrão do oauth2Login seria redirecionar a chamada da API
                        // para o Google; quem leva a pessoa ao login é o frontend, por /oauth2/authorization/google.
                        .authenticationEntryPoint((request, response, failure) -> writeError(response,
                                HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", "Faça login para continuar.")))
                // 5. Configuração do Login com Google (OAuth2)
                .oauth2Login(oauth2 -> oauth2
                        // Serviço que processa o usuário vindo do Google
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(customOAuth2UserService)
                                .oidcUserService(customOidcUserService)
                        )
                        // Handler executado após login com sucesso (Gera JWT e redireciona)
                        .successHandler(oAuth2LoginSuccessHandler)
                        .failureHandler(oAuth2LoginFailureHandler)
                )

                // 6. Adiciona o filtro JWT antes do filtro padrão do Spring
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)

                // 7. Middleware que exige o formulário de perfil preenchido para rotas protegidas
                .addFilterAfter(formRequiredFilter, JwtAuthenticationFilter.class);

        return http.build();
    }

    private static void writeError(HttpServletResponse response, int status, String error, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"status\":%d,\"error\":\"%s\",\"message\":\"%s\"}".formatted(status, error, message));
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(frontendUrl));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
