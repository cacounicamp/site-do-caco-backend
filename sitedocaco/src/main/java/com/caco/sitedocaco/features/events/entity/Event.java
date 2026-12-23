package com.caco.sitedocaco.features.events.entity;

import org.jspecify.annotations.Nullable;
import jakarta.persistence.*;
import org.hibernate.Length;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table
@Data
public class Event {

    public enum EventImportance {
        /** Tem página própria. */
        MAJOR,
        /** Aparece só num modal. */
        MINOR
    }

    public enum EventStatus {
        SCHEDULED,
        HAPPENING,
        ENDED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String title;

    @Column(unique = true, nullable = false)
    private String slug;

    @Column(length = Length.LONG32) // vira text no PostgreSQL; com @Lob virava oid
    private String description;

    private LocalDateTime startDate;
    private LocalDateTime endDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    private @Nullable Location location;

    private @Nullable String coverImage;

    @Enumerated(EnumType.STRING)
    private EventImportance importance;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<EventGalleryItem> galleryItems = new ArrayList<>();

    /** Não é guardado no banco: sai das datas de início e de término. */
    public EventStatus getStatus() {
        LocalDateTime now = LocalDateTime.now();
        if (startDate.isAfter(now)) return EventStatus.SCHEDULED;
        return endDate.isAfter(now) ? EventStatus.HAPPENING : EventStatus.ENDED;
    }
}
