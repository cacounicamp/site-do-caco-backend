package com.caco.sitedocaco.features.events.gallery;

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

/** Serve os arquivos que esperam moderação, para quem tem uma URL assinada (o autor do envio e os admins). */
@Hidden
@RestController
@RequiredArgsConstructor
public class GalleryPreviewController {

    private final SignedTokens tokens;
    private final ObjectProvider<PrivateStorage> privateStorage;

    @GetMapping("/public/gallery-previews/{token}/{filename}")
    public ResponseEntity<Resource> preview(@PathVariable String token, @PathVariable String filename) {
        String key = tokens.verify(GalleryPreviews.PURPOSE, token).orElse(null);
        PrivateStorage storage = privateStorage.getIfAvailable();
        if (key == null || storage == null || storage.size(key).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(GalleryMediaTypes.of(key)))
                .body(storage.resource(key));
    }
}
