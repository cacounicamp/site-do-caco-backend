package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.storage.FileStorage;
import com.caco.sitedocaco.shared.storage.kind.DocumentKind;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import com.caco.sitedocaco.shared.storage.staging.SignedTokens;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

/** Os PDFs dos envios: privados até a aprovação. */
@Slf4j
@Component
@RequiredArgsConstructor
class ExamSubmissionFiles {

    static final String PREVIEW_PURPOSE = "exam-submission-preview";
    private static final String CONTENT_TYPE = "application/pdf";

    private final ObjectProvider<PrivateStorage> privateStorage;
    private final FileStorage fileStorage;
    private final SignedTokens tokens;

    @Value("${app.base-url:}")
    private String baseUrl;

    PrivateStorage storage() {
        PrivateStorage storage = privateStorage.getIfAvailable();
        if (storage == null) {
            throw new BusinessRuleException("O envio de provas não está disponível neste servidor.");
        }
        return storage;
    }

    String put(PrivateStorage storage, byte[] pdf) throws IOException {
        if (pdf.length > DocumentKind.EXAM_PDF.maxSizeBytes()) {
            throw new BusinessRuleException("O PDF final ficou grande demais. Envie menos páginas.");
        }
        String key = "exam-submissions/" + UUID.randomUUID() + ".pdf";
        Path temp = Files.createTempFile("prova-", ".pdf");
        try {
            Files.write(temp, pdf);
            storage.put(key, temp, CONTENT_TYPE);
        } finally {
            Files.deleteIfExists(temp);
        }
        return key;
    }

    String previewUrl(String key) {
        return baseUrl + "/public/exam-submission-files/"
                + tokens.create(PREVIEW_PURPOSE, key, Duration.ofHours(1)) + "/prova.pdf";
    }

    /** Copia para o armazenamento público, desfazendo a cópia se a transação atual não for confirmada. */
    String publish(String key) {
        String url = storage().publish(key, DocumentKind.EXAM_PDF.code() + "/" + UUID.randomUUID() + ".pdf", CONTENT_TYPE);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) return;
                try {
                    fileStorage.delete(url);
                } catch (RuntimeException e) {
                    log.warn("Não foi possível apagar o arquivo público {}", url, e);
                }
            }
        });
        return url;
    }

    void deletePrivateAfterCommit(String key) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deletePrivate(key);
            }
        });
    }

    void deletePrivate(@Nullable String key) {
        if (key == null) return;
        try {
            privateStorage.ifAvailable(storage -> storage.delete(key));
        } catch (RuntimeException e) {
            log.warn("Não foi possível apagar o arquivo privado {}", key, e);
        }
    }
}
