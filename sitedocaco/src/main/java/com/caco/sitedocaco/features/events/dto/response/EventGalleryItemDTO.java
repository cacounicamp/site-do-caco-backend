package com.caco.sitedocaco.features.events.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;

import java.time.LocalDateTime;
import java.util.UUID;

public record EventGalleryItemDTO(
        UUID id,
        String mediaUrl,
        EventGalleryItem.MediaType type,
        @Nullable String caption,
        @Nullable String thumbnailUrl,
        @Nullable String authorName,
        @Nullable LocalDateTime createdAt
) {
    public static EventGalleryItemDTO fromEntity(EventGalleryItem item) {
        boolean showAuthor = item.getUploadedBy() != null && !item.isAnonymous();
        return new EventGalleryItemDTO(
                item.getId(),
                item.getMediaUrl(),
                item.getType(),
                item.getCaption(),
                item.getThumbnailUrl(),
                showAuthor ? item.getUploadedBy().getUsername() : null,
                item.getCreatedAt()
        );
    }
}
