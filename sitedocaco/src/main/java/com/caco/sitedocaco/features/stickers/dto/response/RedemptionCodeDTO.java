package com.caco.sitedocaco.features.stickers.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.stickers.entity.RedemptionCode;

import java.time.LocalDateTime;
import java.util.UUID;

public record RedemptionCodeDTO(
        String code,
        UUID stickerId,
        Boolean oneTimeUse,
        Boolean used,
        @Nullable LocalDateTime expiresAt
) {
    public static RedemptionCodeDTO fromEntity(RedemptionCode entity) {
        return new RedemptionCodeDTO(
                entity.getCode(),
                entity.getSticker() != null ? entity.getSticker().getId() : null,
                entity.getIsOneTimeUse(),
                entity.getIsUsed(),
                entity.getExpiresAt()
        );
    }
}

