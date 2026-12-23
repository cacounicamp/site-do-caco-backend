package com.caco.sitedocaco.features.whatsapp.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import com.caco.sitedocaco.shared.entity.CourseType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record WhatsAppGroupRequest(
        @NotNull CourseType course,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        @Positive int entryYear,
        @NotBlank @Size(max = 512, message = "O link deve ter no máximo 512 caracteres") String whatsappLink
) {}

