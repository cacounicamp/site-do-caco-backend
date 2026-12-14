package com.caco.sitedocaco.features.bulletins.repository;

import com.caco.sitedocaco.features.bulletins.dto.response.BulletinDetailDTO;
import com.caco.sitedocaco.features.bulletins.dto.response.BulletinSummaryDTO;
import com.caco.sitedocaco.features.bulletins.entity.Bulletin;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BulletinRepository extends JpaRepository<Bulletin, UUID> {

    Optional<Bulletin> findBySlug(String slug);

    boolean existsBySlug(String slug);

    // Optimized Query: Returns DTOs directly, skipping the heavy 'content' field and author data
    @Query("SELECT new com.caco.sitedocaco.features.bulletins.dto.response.BulletinSummaryDTO(" +
            "b.id, b.title, b.slug, b.summary, b.publishDate) " +
            "FROM Bulletin b ORDER BY b.publishDate DESC")
    Page<BulletinSummaryDTO> findAllSummaries(Pageable pageable);

    // Full bulletin detail by slug (includes content, without author data)
    @Query("SELECT new com.caco.sitedocaco.features.bulletins.dto.response.BulletinDetailDTO(" +
            "b.id, b.title, b.slug, b.summary, b.content, b.publishDate) " +
            "FROM Bulletin b WHERE b.slug = :slug")
    Optional<BulletinDetailDTO> findDetailBySlug(@Param("slug") String slug);

    // Get all bulletin summaries by author, paginated
    @Query("SELECT new com.caco.sitedocaco.features.bulletins.dto.response.BulletinSummaryDTO(" +
            "b.id, b.title, b.slug, b.summary, b.publishDate) " +
            "FROM Bulletin b WHERE b.author.id = :authorId ORDER BY b.publishDate DESC")
    Page<BulletinSummaryDTO> findAllByAuthor(@Param("authorId") UUID authorId, Pageable pageable);

    // Get full bulletin detail by slug and author (for permission check)
    @Query("SELECT new com.caco.sitedocaco.features.bulletins.dto.response.BulletinDetailDTO(" +
            "b.id, b.title, b.slug, b.summary, b.content, b.publishDate) " +
            "FROM Bulletin b WHERE b.slug = :slug AND b.author.id = :authorId")
    Optional<BulletinDetailDTO> findBySlugAndAuthor(@Param("slug") String slug, @Param("authorId") UUID authorId);
}
