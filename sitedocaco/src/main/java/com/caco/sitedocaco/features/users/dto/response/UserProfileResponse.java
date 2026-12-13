package com.caco.sitedocaco.features.users.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.users.entity.UserProfile;
import com.caco.sitedocaco.shared.entity.CourseType;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        CourseType course,
        @Nullable String otherCourseName,
        int entryYear,
        LocalDateTime createdAt
) {
    public static UserProfileResponse fromEntity(UserProfile profile) {
        return new UserProfileResponse(
                profile.getId(),
                profile.getCourse(),
                profile.getOtherCourseName(),
                profile.getEntryYear(),
                profile.getCreatedAt()
        );
    }
}

