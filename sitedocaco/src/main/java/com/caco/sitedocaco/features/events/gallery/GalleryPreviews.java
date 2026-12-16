package com.caco.sitedocaco.features.events.gallery;

import com.caco.sitedocaco.features.events.dto.response.GallerySubmissionDTO;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem.Status;
import com.caco.sitedocaco.shared.storage.staging.SignedTokens;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Monta a visão de um envio, com URLs temporárias para o que ainda está na área privada. */
@Component
@RequiredArgsConstructor
public class GalleryPreviews {

    static final String PURPOSE = "gallery-preview";
    private static final Duration VALIDITY = Duration.ofHours(1);

    private final SignedTokens tokens;

    @Value("${app.base-url:}")
    private String baseUrl;

    public GallerySubmissionDTO describe(EventGalleryItem item) {
        boolean pending = item.getStatus() == Status.PENDING;
        return new GallerySubmissionDTO(item.getId(), item.getType(), item.getStatus(), item.getCaption(),
                item.isAnonymous(), item.getCreatedAt(),
                item.getMediaUrl() != null ? item.getMediaUrl() : pending ? url(item.getPrivateKey()) : null,
                item.getThumbnailUrl() != null ? item.getThumbnailUrl() : pending ? url(item.getPrivateThumbnailKey()) : null,
                item.getFailureReason());
    }

    private @Nullable String url(@Nullable String key) {
        if (key == null) return null;
        // A extensão no fim deixa o frontend reconhecer um vídeo pela URL.
        String name = key.substring(key.lastIndexOf('/') + 1);
        return baseUrl + "/public/gallery-previews/" + tokens.create(PURPOSE, key, VALIDITY) + "/" + name;
    }
}
