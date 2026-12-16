package com.caco.sitedocaco.features.events.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record StartGalleryVideoDTO(
        @Schema(description = "video/mp4, video/quicktime ou video/webm") @NotBlank String contentType,
        @Schema(description = "Tamanho exato do arquivo, em bytes") @Positive long sizeBytes,
        @Nullable @Size(max = 500) String caption,
        @Nullable Boolean anonymous,
        @AssertTrue(message = "É preciso confirmar que você tem permissão para publicar") boolean consent
) {}
