// main/java/com.caco.sitedocaco.modules.exams.dto.request.CreateExamDTO.java
package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public record CreateExamDTO(
        @NotNull(message = "A disciplina é obrigatória")
        String subjectCode,

        UUID professorId,

        @Nullable Integer year,

        @NotNull(message = "O tipo de prova é obrigatório")
        UUID typeId,

        @NotNull(message = "O link do PDF é obrigatório")
        String fileUrl
) {}