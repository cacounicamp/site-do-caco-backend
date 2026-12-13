package com.caco.sitedocaco.features.events.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import com.caco.sitedocaco.features.events.entity.Event;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.UUID;

public record UpdateEventDTO(
        String title,
        String slug,
        String description,
        LocalDateTime startDate,
        LocalDateTime endDate,
        @Schema(description = "Omitido mantém o local atual")
        UUID locationId,
        @Schema(description = "true deixa o evento sem local")
        Boolean removeLocation,
        MultipartFile coverImage,
        Boolean removeCoverImage,
        Event.EventType type,
        Event.EventImportance importance,
        Event.EventStatus status
) {}