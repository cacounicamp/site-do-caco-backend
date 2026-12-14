package com.caco.sitedocaco.features.exams.dto.response;

import com.caco.sitedocaco.features.exams.entity.ExamType;

import java.util.UUID;

public record ExamTypeDTO(
        UUID id,
        String name,
        int displayOrder
) {
    public static ExamTypeDTO fromEntity(ExamType type) {
        if (type == null) return null;
        return new ExamTypeDTO(type.getId(), type.getName(), type.getDisplayOrder());
    }
}
