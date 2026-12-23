package com.caco.sitedocaco.features.exams.dto.request;


import java.util.UUID;
import jakarta.validation.constraints.Size;

public record UpdateExamDTO(
        String subjectCode,
        UUID professorId,
        Boolean removeProfessor,
        Integer year,
        Boolean removeYear,
        UUID typeId,
        @Size(max = 255, message = "O link do arquivo deve ter no máximo 255 caracteres") String fileUrl
) {}