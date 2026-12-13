package com.caco.sitedocaco.infrastructure.storage.local;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/** Serve por HTTP os arquivos salvos pelo {@link LocalFileStorage}. */
@Configuration
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local")
public class LocalStorageWebConfig implements WebMvcConfigurer {

    @Value("${app.storage.local.dir}")
    private String storageDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(storageDir).toAbsolutePath().toUri().toString();
        registry.addResourceHandler("/public/files/**")
                .addResourceLocations(location.endsWith("/") ? location : location + "/");
    }
}
