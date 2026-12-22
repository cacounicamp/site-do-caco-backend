package com.caco.sitedocaco.features.exams.service;

import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Status;
import com.caco.sitedocaco.features.exams.repository.ExamReportRepository;
import com.caco.sitedocaco.shared.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.Collection;

/** O que acompanha a exclusão de provas: fechar as denúncias abertas e apagar o arquivo, só depois do commit. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExamCleanup {

    public static final String REMOVED_RESPONSE = "A prova foi removida.";

    private final FileStorage fileStorage;
    private final ExamReportRepository reports;

    /** O que basta saber de uma prova que vai embora; evita carregar a entidade antes de uma exclusão em massa. */
    public record RemovedExam(java.util.UUID id, String fileUrl) {
        public static RemovedExam of(Exam exam) {
            return new RemovedExam(exam.getId(), exam.getFileUrl());
        }
    }

    public void afterRemoving(Collection<RemovedExam> exams) {
        for (RemovedExam exam : exams) {
            close(exam.id(), REMOVED_RESPONSE);
            deleteAfterCommit(exam.fileUrl());
        }
    }

    /** Fecha as denúncias abertas da prova como resolvidas. */
    public void close(java.util.UUID examId, String response) {
        reports.findByExamIdAndStatus(examId, Status.OPEN).forEach(report -> {
            report.setStatus(Status.RESOLVED);
            report.setResponse(response);
            report.setResolvedAt(LocalDateTime.now());
        });
    }

    private void deleteAfterCommit(String url) {
        Runnable delete = () -> {
            try {
                fileStorage.delete(url); // ignora URLs que não são do nosso armazenamento
            } catch (RuntimeException e) {
                log.warn("Não foi possível apagar o arquivo {}", url, e);
            }
        };
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            delete.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                delete.run();
            }
        });
    }
}
