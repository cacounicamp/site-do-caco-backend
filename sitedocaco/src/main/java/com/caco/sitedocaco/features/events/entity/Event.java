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
    /*
    1. **`Event`**
        - `UUID id`
        - `String title`
        - `String slug` (único)
        - `String description` (Markdown)
        - `LocalDateTime startDate`
        - `LocalDateTime endDate`
        - `Location location` (ManyToOne Nullable)
        - `String coverImage`
        - `EventImportance importance` (Enum: `MAJOR`, `MINOR`)
            - *Regra:* `MAJOR` = Tem página própria. `MINOR` = Só modal.
        - `EventStatus status`: calculado pelas datas, não é coluna (ver getStatus)
    */

    public enum EventImportance {
        MAJOR,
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

    @Column(length = Length.LONG32) // longtext no MySQL e text no PostgreSQL; com @Lob virava oid
    private String description;

    private LocalDateTime startDate;
    private LocalDateTime endDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    private @Nullable Location location;

    private @Nullable String coverImage;

    @Enumerated(EnumType.STRING)
    private EventImportance importance;

    // Adicionar relacionamento com galeria
    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<EventGalleryItem> galleryItems = new ArrayList<>();

    /** Não é guardado no banco: sai das datas de início e de término. */
    public EventStatus getStatus() {
        LocalDateTime now = LocalDateTime.now();
        if (startDate.isAfter(now)) return EventStatus.SCHEDULED;
        return endDate.isAfter(now) ? EventStatus.HAPPENING : EventStatus.ENDED;
    }

    // Método helper para obter URLs das imagens da galeria
    public List<String> getGalleryImageUrls() {
        return galleryItems.stream()
                .filter(item -> item.getStatus() == EventGalleryItem.Status.APPROVED)
                .filter(item -> item.getType() == EventGalleryItem.MediaType.IMAGE)
                .map(EventGalleryItem::getMediaUrl)
                .toList();
    }
}