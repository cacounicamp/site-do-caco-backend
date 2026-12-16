package com.caco.sitedocaco.features.events.repository;

import com.caco.sitedocaco.features.events.entity.GalleryReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.UUID;

public interface GalleryReportRepository extends JpaRepository<GalleryReport, UUID> {

    boolean existsByItemIdAndReporterId(UUID itemId, UUID reporterId);

    Page<GalleryReport> findAllByOrderByCreatedAtAsc(Pageable pageable);

    @Modifying
    @Query("DELETE FROM GalleryReport r WHERE r.item.id IN :itemIds")
    void deleteByItemIds(@Param("itemIds") Collection<UUID> itemIds);
}
