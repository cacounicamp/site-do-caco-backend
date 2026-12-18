package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ReorderExamTypesDTO(
        /** Todos os tipos existentes, uma vez cada, na ordem desejada. */
        @NotNull(message = "A lista de tipos é obrigatória")
        List<UUID> typeIds
) {}
