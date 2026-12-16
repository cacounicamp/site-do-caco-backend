package com.caco.sitedocaco.features.events.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record SubmitGalleryLinkDTO(
        @NotBlank String url,
        @Nullable @Size(max = 500) String caption,
        @Nullable Boolean anonymous,
        @AssertTrue(message = "É preciso confirmar que você tem permissão para publicar") boolean consent
) {}
