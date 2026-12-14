package com.caco.sitedocaco.shared.config.local;

import com.caco.sitedocaco.features.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Preenche o banco local quando ele está vazio, rodando todos os {@link LocalSeeder} numa única transação.
 * Para recomeçar, apague a pasta {@code sitedocaco/data}.
 */
@Slf4j
@Component
@Profile("local")
@RequiredArgsConstructor
public class LocalDataSeeder implements ApplicationRunner {

    private final UserRepository users;
    /** O Spring entrega a lista já na ordem de {@link SeedOrder}. */
    private final List<LocalSeeder> seeders;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;

        seeders.forEach(LocalSeeder::seed);
        log.info("Banco local preenchido com dados de exemplo.");
    }
}
