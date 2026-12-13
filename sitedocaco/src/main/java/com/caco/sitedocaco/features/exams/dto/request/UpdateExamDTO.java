package com.caco.sitedocaco.features.exams.dto.request;


import java.util.UUID;

public record UpdateExamDTO(
        String subjectCode,
        UUID professorId,
        Boolean removeProfessor,
        Integer year,
        UUID typeId,
        String fileUrl
) {}