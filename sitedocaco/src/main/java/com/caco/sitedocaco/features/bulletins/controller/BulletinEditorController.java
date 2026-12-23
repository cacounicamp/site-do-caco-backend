package com.caco.sitedocaco.features.bulletins.controller;

import org.springframework.http.HttpStatus;
import com.caco.sitedocaco.features.bulletins.dto.request.CreateBulletinDTO;
import com.caco.sitedocaco.features.bulletins.dto.request.UpdateBulletinDTO;
import com.caco.sitedocaco.features.bulletins.dto.response.BulletinDetailDTO;
import com.caco.sitedocaco.features.bulletins.dto.response.BulletinSummaryDTO;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import com.caco.sitedocaco.features.bulletins.service.BulletinService;
import com.caco.sitedocaco.features.users.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/editor/bulletins")
@RequiredArgsConstructor
@PreAuthorize("hasRole('EDITOR')")
@RateLimit(capacity = 120, refillTokens = 120)
public class BulletinEditorController {

    private final BulletinService bulletinService;
    private final UserService userService;

    @GetMapping
    public ResponseEntity<Page<BulletinSummaryDTO>> getMyBulletins(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        UUID userId = userService.getCurrentUser().getId();
        PageRequest pageable = PageRequest.of(page, size, Sort.by("publishDate").descending());
        return ResponseEntity.ok(bulletinService.getBulletinsByAuthor(userId, pageable));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<BulletinDetailDTO> getMyBulletinBySlug(@PathVariable String slug) {
        UUID userId = userService.getCurrentUser().getId();
        return ResponseEntity.ok(bulletinService.getBulletinBySlugAndAuthor(slug, userId));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<BulletinDetailDTO> createBulletin(
            @ModelAttribute @Valid CreateBulletinDTO dto) {
        UUID userId = userService.getCurrentUser().getId();
        BulletinDetailDTO created = bulletinService.createBulletin(dto, userId);
        return ResponseEntity.created(URI.create("/public/bulletins/" + created.slug())).body(created);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<BulletinDetailDTO> updateBulletin(
            @PathVariable UUID id,
            @ModelAttribute @Valid UpdateBulletinDTO dto) {
        UUID userId = userService.getCurrentUser().getId();
        return ResponseEntity.ok(bulletinService.updateBulletin(id, dto, userId, false));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteBulletin(@PathVariable UUID id) {
        UUID userId = userService.getCurrentUser().getId();
        bulletinService.deleteBulletin(id, userId, false);
        return ResponseEntity.noContent().build();
    }
}
