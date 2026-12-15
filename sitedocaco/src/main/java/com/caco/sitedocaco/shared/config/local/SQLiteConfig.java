package com.caco.sitedocaco.shared.config.local;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
@Profile("local")
public class SQLiteConfig {

    @Autowired
    private Environment env;

    @Bean
    public DataSource dataSource() {
        final DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName(env.getProperty("spring.datasource.driver-class-name"));
        String url = env.getProperty("spring.datasource.url");
        createParentDirectory(url);
        dataSource.setUrl(url);
        // SQLite normalmente não exige usuário/senha, mas se precisar, adicione as linhas abaixo
        // dataSource.setUsername(env.getProperty("spring.datasource.username"));
        // dataSource.setPassword(env.getProperty("spring.datasource.password"));
        return dataSource;
    }

    /** O SQLite cria o arquivo sozinho, mas não a pasta. */
    private static void createParentDirectory(String url) {
        if (url == null || !url.startsWith("jdbc:sqlite:")) return;
        Path parent = Path.of(url.substring("jdbc:sqlite:".length())).getParent();
        if (parent == null) return;
        try {
            Files.createDirectories(parent);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
