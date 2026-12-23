package com.caco.sitedocaco.features.bulletins.controller;

import com.caco.sitedocaco.features.bulletins.dto.response.BulletinDetailDTO;
import com.caco.sitedocaco.features.bulletins.dto.response.BulletinSummaryDTO;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import com.caco.sitedocaco.features.bulletins.service.BulletinService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/public/bulletins")
@RequiredArgsConstructor
// Por IP para quem não fez login: a rede da Unicamp inteira pode aparecer como um IP só.
@RateLimit(capacity = 300, refillTokens = 300)
public class BulletinController {

    private final BulletinService bulletinService;

    @GetMapping
    public ResponseEntity<Page<BulletinSummaryDTO>> getAllBulletins(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("publishDate").descending());
        return ResponseEntity.ok(bulletinService.getAllBulletins(pageable));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<BulletinDetailDTO> getBulletinBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(bulletinService.getBulletinBySlug(slug));
    }
}

