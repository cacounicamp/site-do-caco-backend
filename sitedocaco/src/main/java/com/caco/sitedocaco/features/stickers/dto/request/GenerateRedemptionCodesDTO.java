package com.caco.sitedocaco.features.stickers.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDateTime;

public record GenerateRedemptionCodesDTO(
        @Min(value = 1, message = "quantity deve ser >= 1")
        @Max(value = 500, message = "quantity deve ser <= 500")
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        int quantity,
        Boolean oneTimeUse,
        LocalDateTime expiresAt
) {
}

