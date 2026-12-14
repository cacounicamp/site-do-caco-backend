package com.caco.sitedocaco.shared.config.local.seed;

/**
 * O que tem quantidade configurável, com o padrão de cada {@link SeedSize}. São totais: incluem os exemplos
 * fixos (os de {@code MINIMAL}), que são criados mesmo que a quantidade pedida seja menor.
 */
public enum SeedItem {
    //           minimal  small  medium  large
    USERS(             4,    40,    400,  3000),
    BULLETINS(         3,    12,    120,  1000),
    EVENTS(            3,    20,    150,  1200),
    LOCATIONS(         1,     6,     20,    40),
    SUBJECTS(          2,    12,     60,   150),
    PROFESSORS(        1,     8,     45,   120),
    EXAMS(             4,    60,    900,  8000),
    STICKERS(          2,     8,     40,   120),
    BANNERS(           2,     3,      6,    10),
    WARNINGS(          1,     4,     10,    40),
    FORMS(             1,     3,      4,     4),
    /** Respostas de formulário, somando todos. */
    SUBMISSIONS(       0,    20,    300,  2500);

    private final int minimal;
    private final int small;
    private final int medium;
    private final int large;

    SeedItem(int minimal, int small, int medium, int large) {
        this.minimal = minimal;
        this.small = small;
        this.medium = medium;
        this.large = large;
    }

    int defaultFor(SeedSize size) {
        return switch (size) {
            case MINIMAL -> minimal;
            case SMALL -> small;
            case MEDIUM -> medium;
            case LARGE -> large;
        };
    }
}
