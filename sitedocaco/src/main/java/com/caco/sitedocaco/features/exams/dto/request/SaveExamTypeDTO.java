package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveExamTypeDTO(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 60, message = "O nome deve ter no máximo 60 caracteres")
        String name,

        /** Posição nas listas. Omitido: na criação vai para o fim; na edição mantém a atual. */
        Integer displayOrder
) {}
