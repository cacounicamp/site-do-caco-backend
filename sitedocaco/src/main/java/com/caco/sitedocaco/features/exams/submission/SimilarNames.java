package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.shared.util.SearchText;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** "Parecido o bastante para a moderação olhar", não uma certeza. */
final class SimilarNames {

    private static final Set<String> IGNORED = Set.of("prof", "profa", "professor", "professora", "professorie", "dr", "dra",
            "de", "da", "do", "das", "dos", "e");

    private SimilarNames() {
    }

    static boolean same(String a, String b) {
        return words(a).equals(words(b));
    }

    static boolean similar(String a, String b) {
        List<String> first = words(a);
        List<String> second = words(b);
        if (first.isEmpty() || second.isEmpty()) return false;
        String x = String.join(" ", first);
        String y = String.join(" ", second);
        if (x.contains(y) || y.contains(x)) return true;
        // "J. Silva" x "João Silva": cada palavra de um abrevia alguma do outro.
        if (abbreviates(first, second) || abbreviates(second, first)) {
            return true;
        }
        // Mesmo sobrenome.
        String last = first.getLast();
        return last.length() > 3 && last.equals(second.getLast());
    }

    private static boolean abbreviates(List<String> shorter, List<String> longer) {
        return shorter.size() > 1 && shorter.size() <= longer.size()
                && shorter.stream().allMatch(word -> longer.stream().anyMatch(other -> other.startsWith(word)));
    }

    private static List<String> words(String text) {
        return Arrays.stream(SearchText.normalize(text).split("[^a-z0-9]+"))
                .filter(word -> !word.isEmpty() && !IGNORED.contains(word))
                .toList();
    }
}
