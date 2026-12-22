package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import com.caco.sitedocaco.shared.storage.staging.SignedTokens;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Serve o PDF que espera moderação para quem tem a URL assinada, que só os admins recebem. */
@Hidden
@RestController
@RequiredArgsConstructor
public class ExamSubmissionPreviewController {

    private final SignedTokens tokens;
    private final ObjectProvider<PrivateStorage> privateStorage;

    @GetMapping("/public/exam-submission-files/{token}/prova.pdf")
    public ResponseEntity<Resource> preview(@PathVariable String token) {
        String key = tokens.verify(ExamSubmissionFiles.PREVIEW_PURPOSE, token).orElse(null);
        PrivateStorage storage = privateStorage.getIfAvailable();
        if (key == null || storage == null || storage.size(key).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .body(storage.resource(key));
    }
}
