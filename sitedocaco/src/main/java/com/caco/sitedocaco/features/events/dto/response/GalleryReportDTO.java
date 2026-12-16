package com.caco.sitedocaco.features.events.dto.response;

import com.caco.sitedocaco.features.events.entity.GalleryReport;

import java.time.LocalDateTime;
import java.util.UUID;

public record GalleryReportDTO(
        UUID id,
        String reason,
        LocalDateTime createdAt,
        String reporterName,
        String reporterEmail,
        UUID eventId,
        String eventTitle,
        EventGalleryItemDTO item
) {
    public static GalleryReportDTO fromEntity(GalleryReport report) {
        var item = report.getItem();
        return new GalleryReportDTO(report.getId(), report.getReason(), report.getCreatedAt(),
                report.getReporter().getUsername(), report.getReporter().getEmail(),
                item.getEvent().getId(), item.getEvent().getTitle(), EventGalleryItemDTO.fromEntity(item));
    }
}
