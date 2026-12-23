package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.Size;
public record UpdateProfessorDTO(
        @Size(max = 255, message = "O nome deve ter no máximo 255 caracteres") String name
) {}

