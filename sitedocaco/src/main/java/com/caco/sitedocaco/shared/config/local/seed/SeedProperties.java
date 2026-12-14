package com.caco.sitedocaco.shared.config.local.seed;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.Map;

/**
 * As chaves {@code app.local.seed.*}.
 *
 * @param size       tamanho do conjunto de dados
 * @param randomSeed a mesma semente gera os mesmos dados (as datas continuam relativas a hoje)
 * @param amounts    quantidades que sobrepõem as do tamanho, ex.: {@code app.local.seed.amounts.events=500}
 */
@ConfigurationProperties("app.local.seed")
public record SeedProperties(
        @DefaultValue("medium") SeedSize size,
        @DefaultValue("1") long randomSeed,
        @DefaultValue Map<SeedItem, Integer> amounts) {

    public SeedProperties {
        amounts.forEach((item, amount) -> {
            if (amount < 0) {
                throw new IllegalArgumentException("app.local.seed.amounts." + item + " não pode ser negativo");
            }
        });
    }

    public int amount(SeedItem item) {
        return amounts.getOrDefault(item, item.defaultFor(size));
    }
}
