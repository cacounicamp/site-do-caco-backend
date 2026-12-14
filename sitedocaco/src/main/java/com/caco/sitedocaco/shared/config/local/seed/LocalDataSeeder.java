package com.caco.sitedocaco.shared.config.local.seed;

import com.caco.sitedocaco.features.users.repository.UserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Preenche o banco local quando ele está vazio, rodando todos os {@link LocalSeeder} numa única transação.
 * Quanto gerar vem de {@link SeedProperties}. Para recomeçar, apague a pasta {@code sitedocaco/data}.
 */
@Slf4j
@Component
@Profile("local")
@EnableConfigurationProperties(SeedProperties.class)
@RequiredArgsConstructor
public class LocalDataSeeder implements ApplicationRunner {

    private final UserRepository users;
    private final SeedProperties properties;
    private final EntityManager entityManager;
    /** O Spring entrega a lista já na ordem de {@link SeedOrder}. */
    private final List<LocalSeeder> seeders;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            log.info("O banco local já tem dados. Para gerar de novo (ou com outro app.local.seed.size), apague a pasta data/.");
            return;
        }

        log.info("Gerando dados de exemplo, tamanho {}...", properties.size());
        long start = System.currentTimeMillis();
        for (LocalSeeder seeder : seeders) {
            seeder.seed();
            // Sem isso o Hibernate revisa todos os objetos já criados a cada consulta
            entityManager.flush();
            entityManager.clear();
        }
        log.info("Banco local preenchido com dados de exemplo em {} s.", (System.currentTimeMillis() - start) / 1000.0);
    }
}
