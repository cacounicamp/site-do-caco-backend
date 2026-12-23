package com.caco.sitedocaco.features.events.dto.request;

import jakarta.validation.constraints.NotNull;
import com.caco.sitedocaco.features.events.entity.UserEvent;

public record SaveEventRequestDTO(
        @NotNull(message = "O status da participação é obrigatório")
        UserEvent.ParticipationStatus status
) {}