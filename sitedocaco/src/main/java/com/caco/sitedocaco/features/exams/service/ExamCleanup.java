package com.caco.sitedocaco.features.exams.service;

import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Status;
import com.caco.sitedocaco.features.exams.repository.ExamReportRepository;
import com.caco.sitedocaco.shared.storage.StoredFiles;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.UUID;

/** O que acompanha a exclusão de provas: fechar as denúncias abertas e apagar o arquivo, só depois do commit. */
@Component
@RequiredArgsConstructor
public class ExamCleanup {

    public static final String REMOVED_RESPONSE = "A prova foi removida.";

    private final StoredFiles files;
    private final ExamReportRepository reports;

    /** O que basta saber de uma prova que vai embora; evita carregar a entidade antes de uma exclusão em massa. */
    public record RemovedExam(UUID id, String fileUrl) {
        public static RemovedExam of(Exam exam) {
            return new RemovedExam(exam.getId(), exam.getFileUrl());
        }
    }

    public void afterRemoving(Collection<RemovedExam> exams) {
        for (RemovedExam exam : exams) {
            close(exam.id(), REMOVED_RESPONSE);
            files.deletePublicAfterCommit(exam.fileUrl());
        }
    }

    /** Fecha as denúncias abertas da prova como resolvidas. */
    public void close(UUID examId, String response) {
        reports.findByExamIdAndStatus(examId, Status.OPEN).forEach(report -> {
            report.setStatus(Status.RESOLVED);
            report.setResponse(response);
            report.setResolvedAt(LocalDateTime.now());
        });
    }
}
