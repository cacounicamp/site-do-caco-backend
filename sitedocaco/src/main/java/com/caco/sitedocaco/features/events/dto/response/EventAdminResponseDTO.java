package com.caco.sitedocaco.features.events.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.events.entity.Event;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record EventAdminResponseDTO(
        UUID id,
        String title,
        String description,
        LocalDateTime startDate,
        LocalDateTime endDate,
        @Nullable LocationDTO location,
        @Nullable String coverImage,
        Event.EventType type,
        Event.EventImportance importance,
        Event.EventStatus status,
        List<EventGalleryItemDTO> gallery,
        EventParticipationStatsDTO participationStats
) {}