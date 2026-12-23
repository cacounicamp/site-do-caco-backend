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
@RequestMapping("/admin/bulletins")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@RateLimit(capacity = 120, refillTokens = 120)
public class BulletinAdminController {

    private final BulletinService bulletinService;
    private final UserService userService;

    @GetMapping
    public ResponseEntity<Page<BulletinSummaryDTO>> getAllBulletins(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("publishDate").descending());
        return ResponseEntity.ok(bulletinService.getAllBulletins(pageable));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<BulletinDetailDTO> getBulletinBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(bulletinService.getBulletinBySlug(slug));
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
        return ResponseEntity.ok(bulletinService.updateBulletin(id, dto, null, true));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteBulletin(@PathVariable UUID id) {
        bulletinService.deleteBulletin(id, null, true);
        return ResponseEntity.noContent().build();
    }
}
