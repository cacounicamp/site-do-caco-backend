package com.caco.sitedocaco.features.stickers.repository;

import com.caco.sitedocaco.features.stickers.entity.Sticker;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface StickerRepository extends JpaRepository<Sticker, UUID> {
    boolean existsByNameIgnoreCase(String name);

    @Query("SELECT s FROM Sticker s LEFT JOIN FETCH s.originEvent ORDER BY s.createdAt DESC")
    Page<Sticker> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Sticker s SET s.originEvent = null WHERE s.originEvent.id = :eventId")
    void detachFromEvent(@Param("eventId") UUID eventId);
}
