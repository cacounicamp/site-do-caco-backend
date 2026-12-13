package com.caco.sitedocaco.features.events.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.events.entity.Location;

import java.util.UUID;

public record LocationDTO(
        UUID id,
        String name,
        @Nullable String address,
        @Nullable String locationUrl
) {
    /** @return null quando o evento não tem local */
    public static LocationDTO fromEntity(Location location) {
        if (location == null) return null;
        return new LocationDTO(location.getId(), location.getName(), location.getAddress(), location.getLocationUrl());
    }
}
