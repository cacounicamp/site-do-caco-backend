package com.caco.sitedocaco.features.exams.dto.response;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * As denúncias abertas de uma prova.
 *
 * @param exam vazio se a prova já foi removida; as denúncias podem ser recusadas com uma resposta
 */
public record ExamReportGroupDTO(UUID examId, @Nullable ExamInfo exam, List<ExamReportDTO> reports) {

    public record ExamInfo(UUID id, String title, String fileUrl, String subjectCode, String subjectName,
                           @Nullable UUID professorId, @Nullable String professorName,
                           UUID typeId, String typeName, @Nullable Integer year) {}
}
