package com.caco.sitedocaco.shared.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Comparação de texto para buscas, sem diferenciar acentos nem maiúsculas. É feita em Java, e não no banco,
 * porque PostgreSQL e SQLite tratam acentos de formas diferentes.
 */
public final class SearchText {

    private SearchText() {
    }

    public static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .strip();
    }
}
