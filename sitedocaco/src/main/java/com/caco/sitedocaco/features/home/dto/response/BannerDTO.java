package com.caco.sitedocaco.features.home.dto.response;

import org.jspecify.annotations.Nullable;
import java.util.UUID;

public record BannerDTO(
        UUID id,
        String title,
        @Nullable String imageUrl,
        String targetLink
) {}