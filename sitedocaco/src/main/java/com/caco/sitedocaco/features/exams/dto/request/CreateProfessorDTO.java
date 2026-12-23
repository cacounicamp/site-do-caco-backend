package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProfessorDTO(
        @NotBlank(message = "O nome do professorie é obrigatório")
        @Size(max = 255, message = "O nome deve ter no máximo 255 caracteres") String name
) {}

