package com.caco.sitedocaco.shared.config.local;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("local")
public class LocalWebConfig {

    /** Libera o "Google falso" sem mexer nas regras de segurança da aplicação. */
    @Bean
    @Order(1)
    public SecurityFilterChain localOAuthFilterChain(HttpSecurity http) {
        return http.securityMatcher("/dev/**")
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }
}
