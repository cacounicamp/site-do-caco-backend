package com.caco.sitedocaco.features.events.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.entity.UserEvent;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record EventResponseDTO(
        UUID id,
        String title,
        String slug,
        String description,
        LocalDateTime startDate,
        LocalDateTime endDate,
        @Nullable LocationDTO location,
        @Nullable String coverImage,
        Event.EventType type,
        Event.EventImportance importance,
        Event.EventStatus status,
        List<EventGalleryItemDTO> gallery,
        UserEvent.@Nullable ParticipationStatus userParticipationStatus
) {
    public static EventResponseDTO fromEntity(
            Event event,
            List<EventGalleryItemDTO> gallery,
            UserEvent.ParticipationStatus userStatus
    ) {
        return new EventResponseDTO(
                event.getId(),
                event.getTitle(),
                event.getSlug(),
                event.getDescription(),
                event.getStartDate(),
                event.getEndDate(),
                LocationDTO.fromEntity(event.getLocation()),
                event.getCoverImage(),
                event.getType(),
                event.getImportance(),
                event.getStatus(),
                gallery,
                userStatus
        );
    }
}