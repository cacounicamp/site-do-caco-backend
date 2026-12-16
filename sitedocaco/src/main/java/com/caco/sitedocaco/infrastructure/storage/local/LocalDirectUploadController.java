package com.caco.sitedocaco.infrastructure.storage.local;

import com.caco.sitedocaco.shared.storage.staging.SignedTokens;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/** Faz o papel do S3 no envio direto quando o armazenamento é local. A autorização é o token assinado. */
@Hidden
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local")
public class LocalDirectUploadController {

    private final SignedTokens tokens;
    private final LocalPrivateStorage storage;

    @PutMapping("/public/direct-uploads/{token}")
    public ResponseEntity<Void> upload(@PathVariable String token, HttpServletRequest request) throws IOException {
        String value = tokens.verify(LocalPrivateStorage.UPLOAD_PURPOSE, token).orElse(null);
        if (value == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        String[] parts = value.split(" ", 2);
        storage.receive(parts[1], Long.parseLong(parts[0]), request.getInputStream());
        return ResponseEntity.ok().build();
    }
}
