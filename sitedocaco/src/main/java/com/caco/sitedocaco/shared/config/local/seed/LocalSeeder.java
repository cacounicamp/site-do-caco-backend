package com.caco.sitedocaco.shared.config.local.seed;

/**
 * Dados de exemplo de uma funcionalidade, para o ambiente local. Cada uma tem o seu em
 * {@code features/<nome>/seed}; basta ser um bean do perfil {@code local} para o {@link LocalDataSeeder} rodar.
 * Todo o conteúdo é fictício.
 */
public interface LocalSeeder {
    void seed();
}
