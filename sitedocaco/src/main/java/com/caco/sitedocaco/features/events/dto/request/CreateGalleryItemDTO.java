package com.caco.sitedocaco.features.events.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

public record CreateGalleryItemDTO(
        @Schema(description = "Envie exatamente um entre image e mediaUrl")
        MultipartFile image,
        @Schema(description = "Envie exatamente um entre image e mediaUrl")
        String mediaUrl,
        @NotNull EventGalleryItem.MediaType type,
        String caption
) {
    public void validate() {
        // Validar que apenas um dos dois campos está preenchido
        if ((image != null && mediaUrl != null) || (image == null && mediaUrl == null)) {
            throw new IllegalArgumentException("Deve fornecer apenas 'image' (multipart) OU 'mediaUrl', nunca ambos ou nenhum");
        }
    }
}

