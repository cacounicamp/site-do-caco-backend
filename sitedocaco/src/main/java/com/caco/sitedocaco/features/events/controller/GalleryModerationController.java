package com.caco.sitedocaco.features.events.controller;

import com.caco.sitedocaco.features.events.dto.request.ReviewGalleryItemsDTO;
import com.caco.sitedocaco.features.events.dto.response.GalleryModerationItemDTO;
import com.caco.sitedocaco.features.events.dto.response.GalleryReportDTO;
import com.caco.sitedocaco.features.events.dto.response.GalleryReviewResultDTO;
import com.caco.sitedocaco.features.events.gallery.GalleryModerationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Moderação das galerias. Para tirar do ar um item já aprovado (por uma denúncia, por exemplo),
 * use {@code DELETE /admin/events/{eventId}/gallery/{itemId}}, que também apaga os arquivos.
 */
@RestController
@RequestMapping("/admin/gallery")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class GalleryModerationController {

    private final GalleryModerationService moderation;

    @GetMapping("/pending")
    public Page<GalleryModerationItemDTO> pending(@ParameterObject @PageableDefault(size = 30) Pageable pageable) {
        // A ordem (mais antigos primeiro) é fixa; só a página é do cliente.
        return moderation.pending(PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
    }

    @PostMapping("/review")
    public List<GalleryReviewResultDTO> review(@Valid @RequestBody ReviewGalleryItemsDTO dto) {
        return moderation.review(dto.ids(), dto.decision());
    }

    @GetMapping("/reports")
    public Page<GalleryReportDTO> reports(@ParameterObject @PageableDefault(size = 30) Pageable pageable) {
        return moderation.reports(PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
    }

    @DeleteMapping("/reports/{reportId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dismissReport(@PathVariable UUID reportId) {
        moderation.dismissReport(reportId);
    }
}
