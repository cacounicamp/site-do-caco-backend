package com.caco.sitedocaco.features.events.dto.request;

import com.caco.sitedocaco.features.events.entity.Event;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreateEventDTO(
        @NotBlank(message = "O título é obrigatório")
        @Size(max = 255, message = "O título deve ter no máximo 255 caracteres") String title,

        @NotBlank(message = "O slug é obrigatório")
        @Size(max = 255, message = "O slug deve ter no máximo 255 caracteres") String slug,

        @NotBlank(message = "A descrição é obrigatória")
        String description,

        @NotNull(message = "A data de início é obrigatória")
        LocalDateTime startDate,

        @NotNull(message = "A data de término é obrigatória")
        LocalDateTime endDate,

        UUID locationId,
        MultipartFile coverImage,

        @NotNull(message = "A importância é obrigatória")
        Event.EventImportance importance
) {}