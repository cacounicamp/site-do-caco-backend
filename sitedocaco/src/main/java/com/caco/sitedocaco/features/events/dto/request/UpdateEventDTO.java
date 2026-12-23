package com.caco.sitedocaco.features.events.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import com.caco.sitedocaco.features.events.entity.Event;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.Size;

public record UpdateEventDTO(
        @Size(max = 255, message = "O título deve ter no máximo 255 caracteres") String title,
        @Size(max = 255, message = "O slug deve ter no máximo 255 caracteres") String slug,
        String description,
        LocalDateTime startDate,
        LocalDateTime endDate,
        @Schema(description = "Omitido mantém o local atual")
        UUID locationId,
        @Schema(description = "true deixa o evento sem local")
        Boolean removeLocation,
        MultipartFile coverImage,
        Boolean removeCoverImage,
        Event.EventImportance importance
) {}