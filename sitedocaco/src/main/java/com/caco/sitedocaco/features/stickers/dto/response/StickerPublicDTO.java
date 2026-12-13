package com.caco.sitedocaco.features.stickers.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.events.dto.response.EventSummaryDTO;
import com.caco.sitedocaco.features.stickers.entity.Sticker;

import java.time.LocalDateTime;
import java.util.UUID;

public record StickerPublicDTO(
        UUID id,
        String name,
        @Nullable String description,
        String imageUrl,
        @Nullable EventSummaryDTO originEvent,
        LocalDateTime createdAt
) {
    public static StickerPublicDTO fromEntity(Sticker sticker) {
        return new StickerPublicDTO(
                sticker.getId(),
                sticker.getName(),
                sticker.getDescription(),
                sticker.getImageUrl(),
                sticker.getOriginEvent() != null ? EventSummaryDTO.fromEntity(sticker.getOriginEvent()) : null,
                sticker.getCreatedAt()
        );
    }
}

