package com.caco.sitedocaco.features.events.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record ReviewGalleryItemsDTO(
        @NotEmpty @Size(max = 200) List<@NotNull UUID> ids,
        @NotNull Decision decision
) {
    public enum Decision { APPROVE, REJECT }
}
