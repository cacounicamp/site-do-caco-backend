package com.caco.sitedocaco.features.exams.dto.response;


import org.jspecify.annotations.Nullable;
import java.util.UUID;

public record ExamWithoutSubjectDTO(
        UUID id,
        @Nullable Integer year,
        ExamTypeDTO type,
        String fileUrl
) {
}
