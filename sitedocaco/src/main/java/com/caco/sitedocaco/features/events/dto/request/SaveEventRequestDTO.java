package com.caco.sitedocaco.features.events.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import com.caco.sitedocaco.features.events.entity.UserEvent;

public record SaveEventRequestDTO(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        UserEvent.ParticipationStatus status
) {}