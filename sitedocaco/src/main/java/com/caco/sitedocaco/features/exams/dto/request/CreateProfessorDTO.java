package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreateProfessorDTO(
        @NotBlank(message = "O nome do professorie é obrigatório")
        String name
) {}

