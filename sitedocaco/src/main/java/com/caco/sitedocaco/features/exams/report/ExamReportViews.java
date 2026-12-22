package com.caco.sitedocaco.features.exams.report;

import com.caco.sitedocaco.features.exams.dto.response.ExamReportDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamReportDTO.Proposed;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.ExamReport;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Kind;
import com.caco.sitedocaco.features.exams.submission.ExamChoices;
import com.caco.sitedocaco.features.exams.submission.ExamChoices.Catalog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Monta a visão de uma denúncia, para quem a fez ou para os admins. */
@Component
@RequiredArgsConstructor
class ExamReportViews {

    private final ExamChoices choices;

    /** Como uma prova é descrita numa denúncia: "MC102 - P1 (2023) - Maria da Silva". */
    static String title(Exam exam) {
        StringBuilder title = new StringBuilder(exam.getSubject().getSubjectCode());
        if (exam.getType() != null) title.append(" - ").append(exam.getType().getName());
        if (exam.getYear() != null) title.append(" (").append(exam.getYear()).append(")");
        if (exam.getProfessor() != null) title.append(" - ").append(exam.getProfessor().getName());
        return title.toString();
    }

    ExamReportDTO describe(ExamReport r, Catalog catalog, boolean forAdmin) {
        Proposed proposed = null;
        if (r.getKind() == Kind.CORRECTION) {
            proposed = new Proposed(
                    r.getSubjectCode() == null && r.getNewSubjectCode() == null ? null
                            : choices.subject(catalog, r.getSubjectCode(), r.getNewSubjectCode(), r.getNewSubjectName()),
                    choices.professor(catalog, r.getProfessorId(), r.getNewProfessorName()),
                    r.isNoProfessor(),
                    r.getTypeId() == null && r.getNewTypeName() == null ? null
                            : choices.type(catalog, r.getTypeId(), r.getNewTypeName()),
                    r.getYear(),
                    r.isNoYear());
        }
        ExamReportDTO.Reporter reporter = forAdmin
                ? new ExamReportDTO.Reporter(r.getReporter().getId(), r.getReporter().getUsername(), r.getReporter().getEmail())
                : null;
        return new ExamReportDTO(r.getId(), r.getExamId(), r.getExamTitle(), r.getKind(), r.getReason(),
                r.getExplanation(), r.getStatus(), r.getResponse(), r.getCreatedAt(), r.getResolvedAt(), proposed, reporter);
    }
}
