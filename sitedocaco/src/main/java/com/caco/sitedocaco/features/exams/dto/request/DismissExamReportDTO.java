package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DismissExamReportDTO(
        @NotBlank(message = "Explique a quem denunciou por que não foi aceita")
        @Size(max = 500, message = "A resposta deve ter no máximo 500 caracteres")
        String response
) {}
