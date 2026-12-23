// main/java/com.caco.sitedocaco.modules.exams.dto.request.CreateExamDTO.java
package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
        @Size(max = 255, message = "O link do arquivo deve ter no máximo 255 caracteres") String fileUrl
) {}