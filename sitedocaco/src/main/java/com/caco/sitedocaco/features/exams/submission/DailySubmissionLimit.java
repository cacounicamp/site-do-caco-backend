package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Quantas provas cada conta enviou hoje. Só em memória, de propósito: gravado no banco (e nos backups), isso ligaria
 * uma conta ao dia de um envio, que é anônimo. O preço é a contagem recomeçar quando a aplicação reinicia.
 */
@Component
public class DailySubmissionLimit {

    private final int maxPerDay;
    private final Map<UUID, Integer> counts = new HashMap<>();
    private LocalDate day = LocalDate.now();

    public DailySubmissionLimit(@Value("${app.exams.submissions.max-per-day:5}") int maxPerDay) {
        this.maxPerDay = maxPerDay;
    }

    /** @return o dia em que o envio foi contado, para {@link #release} */
    synchronized LocalDate reserve(UUID userId) {
        LocalDate today = LocalDate.now();
        if (!today.equals(day)) {
            counts.clear();
            day = today;
        }
        if (counts.getOrDefault(userId, 0) >= maxPerDay) {
            throw new BusinessRuleException("Você atingiu o limite de " + maxPerDay + " provas por dia. Volte amanhã.");
        }
        counts.merge(userId, 1, Integer::sum);
        return today;
    }

    /** Devolve a vaga de um envio que não deu certo. */
    synchronized void release(UUID userId, LocalDate reservedOn) {
        if (reservedOn.equals(day)) counts.computeIfPresent(userId, (id, count) -> count > 1 ? count - 1 : null);
    }

    public synchronized void clear() {
        counts.clear();
    }
}
