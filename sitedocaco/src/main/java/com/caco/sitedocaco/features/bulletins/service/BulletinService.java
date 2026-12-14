package com.caco.sitedocaco.features.bulletins.service;

import com.caco.sitedocaco.features.bulletins.dto.request.CreateBulletinDTO;
import com.caco.sitedocaco.features.bulletins.dto.request.UpdateBulletinDTO;
import com.caco.sitedocaco.features.bulletins.dto.response.BulletinDetailDTO;
import com.caco.sitedocaco.features.bulletins.dto.response.BulletinSummaryDTO;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.service.UserService;
import com.caco.sitedocaco.features.bulletins.entity.Bulletin;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import com.caco.sitedocaco.features.bulletins.repository.BulletinRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BulletinService {

    private final BulletinRepository bulletinRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<BulletinSummaryDTO> getLatestBulletins(int limit) {
        return bulletinRepository.findAllSummaries(PageRequest.of(0, limit)).map(this::toSummary).getContent();
    }

    @Transactional(readOnly = true)
    public Page<BulletinSummaryDTO> getAllBulletins(Pageable pageable) {
        return bulletinRepository.findAllSummaries(pageable).map(this::toSummary);
    }

    @Transactional(readOnly = true)
    public BulletinDetailDTO getBulletinBySlug(String slug) {
        return bulletinRepository.findDetailBySlug(slug).map(this::toDetail)
                .orElseThrow(() -> new ResourceNotFoundException("Informe não encontrado: " + slug));
    }

    @Transactional(readOnly = true)
    public Page<BulletinSummaryDTO> getBulletinsByAuthor(UUID authorId, Pageable pageable) {
        return bulletinRepository.findAllByAuthor(authorId, pageable).map(this::toSummary);
    }

    @Transactional(readOnly = true)
    public BulletinDetailDTO getBulletinBySlugAndAuthor(String slug, UUID authorId) {
        return bulletinRepository.findBySlugAndAuthor(slug, authorId).map(this::toDetail)
                .orElseThrow(() -> new ResourceNotFoundException("Informe não encontrado ou você não é o autor"));
    }

    @Transactional
    public BulletinDetailDTO createBulletin(CreateBulletinDTO dto, UUID authorId) {
        User author = userService.getUserById(authorId);

        // Valida unicidade do slug
        if (bulletinRepository.existsBySlug(dto.slug())) {
            throw new IllegalArgumentException("Já existe um informe com este slug: " + dto.slug());
        }

        Bulletin bulletin = new Bulletin();
        bulletin.setTitle(dto.title());
        bulletin.setSlug(dto.slug());
        bulletin.setSummary(dto.summary());
        bulletin.setContent(dto.content());
        bulletin.setAuthor(author);
        bulletin.setPublishDate(LocalDateTime.now());

        return toDetailDTO(bulletinRepository.save(bulletin));
    }

    @Transactional
    public BulletinDetailDTO updateBulletin(UUID id, UpdateBulletinDTO dto, UUID requesterId, boolean isAdmin) {
        Bulletin bulletin = bulletinRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Informe não encontrado"));

        validateOwnership(bulletin, requesterId, isAdmin);

        if (dto.title() != null && !dto.title().isBlank()) {
            bulletin.setTitle(dto.title());
        }

        if (dto.slug() != null && !dto.slug().isBlank()) {
            // Se o slug está sendo alterado, valida unicidade
            if (!dto.slug().equals(bulletin.getSlug()) && bulletinRepository.existsBySlug(dto.slug())) {
                throw new IllegalArgumentException("Já existe um informe com este slug: " + dto.slug());
            }
            bulletin.setSlug(dto.slug());
        }

        if (dto.summary() != null) bulletin.setSummary(dto.summary());
        if (dto.content() != null) bulletin.setContent(dto.content());

        return toDetailDTO(bulletinRepository.save(bulletin));
    }

    @Transactional
    public void deleteBulletin(UUID id, UUID requesterId, boolean isAdmin) {
        Bulletin bulletin = bulletinRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Informe não encontrado"));

        validateOwnership(bulletin, requesterId, isAdmin);

        bulletinRepository.delete(bulletin);
    }

    private void validateOwnership(Bulletin bulletin, UUID requesterId, boolean isAdmin) {
        if (isAdmin) return;
        if (!bulletin.getAuthor().getId().equals(requesterId)) {
            throw new AccessDeniedException("Você só pode alterar informes criados por você.");
        }
    }

    private BulletinDetailDTO toDetailDTO(Bulletin bulletin) {
        return new BulletinDetailDTO(
                bulletin.getId(),
                bulletin.getTitle(),
                bulletin.getSlug(),
                bulletin.getSummary(),
                bulletin.getContent(),
                bulletin.getPublishDate()
        );
    }

    private BulletinSummaryDTO toSummary(BulletinSummaryDTO dto) {
        return new BulletinSummaryDTO(dto.id(), dto.title(), dto.slug(),
                dto.summary(), dto.publishDate());
    }

    private BulletinDetailDTO toDetail(BulletinDetailDTO dto) {
        return new BulletinDetailDTO(dto.id(), dto.title(), dto.slug(),
                dto.summary(), dto.content(), dto.publishDate());
    }
}
