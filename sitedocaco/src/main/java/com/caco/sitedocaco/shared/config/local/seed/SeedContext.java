package com.caco.sitedocaco.shared.config.local.seed;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Random;

/** O que todo {@link LocalSeeder} precisa saber: quanto gerar e de onde tirar o "acaso". */
@Component
@Profile("local")
@RequiredArgsConstructor
public class SeedContext {

    private final SeedProperties properties;

    public int amount(SeedItem item) {
        return properties.amount(item);
    }

    /** Em {@code MINIMAL} só existem os exemplos fixos, sem enfeite. */
    public boolean isMinimal() {
        return properties.size() == SeedSize.MINIMAL;
    }

    /** Um gerador por seeder: mudar um não embaralha os dados dos outros. */
    public Random random(Class<?> seeder) {
        return new Random(properties.randomSeed() * 31 + seeder.getSimpleName().hashCode());
    }
}
