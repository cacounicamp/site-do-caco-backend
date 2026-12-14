package com.caco.sitedocaco.features.bulletins.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record BulletinSummaryDTO(
        UUID id,
        String title,
        String slug,
        String summary,
        LocalDateTime publishDate
) {}