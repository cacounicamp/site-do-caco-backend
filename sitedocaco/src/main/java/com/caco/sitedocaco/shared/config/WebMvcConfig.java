package com.caco.sitedocaco.shared.config;

import com.caco.sitedocaco.shared.security.ratelimit.RateLimitInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final RateLimitInterceptor rateLimitInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Sem o /api: ele é o context path e já foi removido quando o padrão é avaliado.
        registry.addInterceptor(rateLimitInterceptor).addPathPatterns("/**");
    }
}
