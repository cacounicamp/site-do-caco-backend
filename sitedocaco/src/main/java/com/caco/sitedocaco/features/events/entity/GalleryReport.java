package com.caco.sitedocaco.features.events.entity;

import com.caco.sitedocaco.features.users.entity.User;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/** Denúncia de um item publicado na galeria de um evento. Cada pessoa denuncia um item no máximo uma vez. */
@Entity
@Table(name = "gallery_report", uniqueConstraints = @UniqueConstraint(columnNames = {"item_id", "reporter_id"}))
@Data
public class GalleryReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private EventGalleryItem item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @Column(nullable = false, length = 1000)
    private String reason;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
