package com.caco.sitedocaco.features.events.repository;

import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface EventGalleryItemRepository extends JpaRepository<EventGalleryItem, UUID> {

    List<EventGalleryItem> findByEventId(UUID eventId);

    /** A galeria pública de um evento, do mais antigo para o mais novo. */
    @Query("""
            SELECT g FROM EventGalleryItem g LEFT JOIN FETCH g.uploadedBy
            WHERE g.event.id = :eventId AND g.status = 'APPROVED'
            ORDER BY g.createdAt ASC NULLS FIRST, g.id ASC
            """)
    List<EventGalleryItem> findApprovedByEventId(@Param("eventId") UUID eventId);

    List<EventGalleryItem> findByEventIdAndUploadedByIdOrderByCreatedAtDesc(UUID eventId, UUID userId);

    Page<EventGalleryItem> findByStatusOrderByCreatedAtAsc(Status status, Pageable pageable);

    List<EventGalleryItem> findByStatusOrderByCreatedAtAsc(Status status);

    List<EventGalleryItem> findByStatusAndCreatedAtBefore(Status status, LocalDateTime before);

    long countByEventIdAndUploadedByIdAndStatusIn(UUID eventId, UUID userId, Collection<Status> statuses);

    /** Só altera se o item ainda está em conversão (pode ter sido retirado enquanto o ffmpeg rodava). */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE EventGalleryItem g SET g.status = 'PENDING', g.privateKey = :mediaKey, g.privateThumbnailKey = :thumbnailKey
            WHERE g.id = :id AND g.status = 'PROCESSING'
            """)
    int finishProcessing(@Param("id") UUID id, @Param("mediaKey") String mediaKey, @Param("thumbnailKey") String thumbnailKey);

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE EventGalleryItem g SET g.status = 'FAILED', g.privateKey = null, g.failureReason = :reason
            WHERE g.id = :id AND g.status = 'PROCESSING'
            """)
    int failProcessing(@Param("id") UUID id, @Param("reason") String reason);
}
