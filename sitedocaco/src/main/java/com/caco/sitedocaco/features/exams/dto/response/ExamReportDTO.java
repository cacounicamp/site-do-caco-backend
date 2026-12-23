package com.caco.sitedocaco.features.exams.dto.response;

import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO.Choice;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Kind;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Reason;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Status;
import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Uma denúncia. Para quem a fez, {@code reporter} vem vazio.
 *
 * @param examId    pode apontar para uma prova que já foi removida
 * @param examTitle como a prova era descrita no momento da denúncia
 * @param proposed  só em correções
 */
public record ExamReportDTO(
        UUID id,
        UUID examId,
        String examTitle,
        Kind kind,
        @Nullable Reason reason,
        String explanation,
        Status status,
        @Nullable String response,
        LocalDateTime createdAt,
        @Nullable LocalDateTime resolvedAt,
        @Nullable Proposed proposed,
        @Nullable Reporter reporter
) {
    /**
     * Cada campo vem vazio quando a pessoa não sugeriu mudar aquilo.
     *
     * @param noProfessor sugere que a prova fique sem professorie
     * @param noYear      sugere que a prova fique sem ano
     */
    public record Proposed(@Nullable Choice subject, @Nullable Choice professor, boolean noProfessor,
                           @Nullable Choice type, @Nullable Integer year, boolean noYear) {}

    public record Reporter(UUID id, String name, String email) {}
}
