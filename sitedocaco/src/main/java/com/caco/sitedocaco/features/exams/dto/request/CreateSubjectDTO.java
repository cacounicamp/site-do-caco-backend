package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSubjectDTO(
        @NotBlank(message = "O código da disciplina é obrigatório")
        @Size(max = 20, message = "O código da disciplina deve ter no máximo 20 caracteres") String subjectCode,

        @NotBlank(message = "O nome da disciplina é obrigatório")
        @Size(max = 255, message = "O nome da disciplina deve ter no máximo 255 caracteres") String name
) {}