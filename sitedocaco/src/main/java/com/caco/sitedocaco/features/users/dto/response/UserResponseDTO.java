package com.caco.sitedocaco.features.users.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.shared.entity.Role;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponseDTO(
        UUID id,
        String name,
        String email,
        @Nullable String avatarUrl,
        Role role,
        boolean suspended,
        LocalDateTime createdAt,
        @Nullable String whatsappGroupLink
) {
    public static UserResponseDTO fromEntity(User user) {
        return new UserResponseDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getRole(),
                user.isSuspended(),
                user.getCreatedAt(),
                null
        );
    }

    public static UserResponseDTO fromEntity(User user, String whatsappGroupLink) {
        return new UserResponseDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getRole(),
                user.isSuspended(),
                user.getCreatedAt(),
                whatsappGroupLink
        );
    }
}



