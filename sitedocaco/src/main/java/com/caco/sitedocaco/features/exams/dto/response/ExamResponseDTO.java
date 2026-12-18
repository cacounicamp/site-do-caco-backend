// main/java/com.caco.sitedocaco.modules.exams.dto.response.ExamResponseDTO.java
package com.caco.sitedocaco.features.exams.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.Subject;

import java.util.UUID;

public record ExamResponseDTO(
        UUID id,
        String subjectCode,
        String subjectName,
        @Nullable Integer year,
        ExamTypeDTO type,
        String fileUrl
) {
    public static ExamResponseDTO fromEntity(Exam exam) {
        Subject subject = exam.getSubject();
        return new ExamResponseDTO(
                exam.getId(),
                subject != null ? subject.getSubjectCode() : null,
                subject != null ? subject.getName() : null,
                exam.getYear(),
                ExamTypeDTO.fromEntity(exam.getType()),
                exam.getFileUrl()
        );
    }
}