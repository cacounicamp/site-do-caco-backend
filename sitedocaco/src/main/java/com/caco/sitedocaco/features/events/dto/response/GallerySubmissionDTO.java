package com.caco.sitedocaco.features.events.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;
import java.util.UUID;

/** Um envio, como visto por quem o enviou. */
public record GallerySubmissionDTO(
        UUID id,
        EventGalleryItem.MediaType type,
        EventGalleryItem.Status status,
        @Nullable String caption,
        boolean anonymous,
        @Nullable LocalDateTime createdAt,
        @Schema(description = "URL pública se aprovado; temporária (1 hora) se pendente") @Nullable String mediaUrl,
        @Schema(description = "URL pública se aprovado; temporária (1 hora) se pendente") @Nullable String thumbnailUrl,
        @Nullable String failureReason
) {}
