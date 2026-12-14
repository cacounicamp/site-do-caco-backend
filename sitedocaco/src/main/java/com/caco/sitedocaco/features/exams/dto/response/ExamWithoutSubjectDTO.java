package com.caco.sitedocaco.features.exams.dto.response;


import java.util.UUID;

public record ExamWithoutSubjectDTO(
        UUID id,
        Integer year,
        ExamTypeDTO type,
        String fileUrl
) {
}
