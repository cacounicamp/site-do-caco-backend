package com.caco.sitedocaco.features.events.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.springframework.web.multipart.MultipartFile;

public record SubmitGalleryPhotoDTO(
        @NotNull MultipartFile image,
        @Nullable @Size(max = 500) String caption,
        @Nullable Boolean anonymous,
        @AssertTrue(message = "É preciso confirmar que você tem permissão para publicar") boolean consent
) {}
