package com.caco.sitedocaco.features.home.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.shared.entity.SeverityLevel;

import java.time.LocalDateTime;
import java.util.UUID;

public record WarningDTO(
        UUID id,
        String markdownText,
        @Nullable SeverityLevel severityLevel,
        LocalDateTime startsAt,
        LocalDateTime expiresAt
) {}