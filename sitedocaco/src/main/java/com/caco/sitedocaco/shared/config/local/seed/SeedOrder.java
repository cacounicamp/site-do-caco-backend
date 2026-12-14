package com.caco.sitedocaco.shared.config.local.seed;

/** Ordem dos {@link LocalSeeder}, para usar em {@code @Order}: quem usa dados de outro roda depois dele. */
public final class SeedOrder {
    public static final int USERS = 1;
    public static final int CONTENT = 2;
    /** Depende de algo criado em {@link #CONTENT}. */
    public static final int USES_CONTENT = 3;

    private SeedOrder() {
    }
}
