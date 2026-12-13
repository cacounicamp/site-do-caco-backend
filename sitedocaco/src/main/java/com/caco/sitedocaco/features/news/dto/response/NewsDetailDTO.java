package com.caco.sitedocaco.features.news.dto.response;

import org.jspecify.annotations.Nullable;
import java.time.LocalDateTime;
import java.util.UUID;

public record NewsDetailDTO(
        UUID id,
        String title,
        String slug,
        String summary,
        String content,
        @Nullable String coverImage,
        LocalDateTime publishDate
) {}

