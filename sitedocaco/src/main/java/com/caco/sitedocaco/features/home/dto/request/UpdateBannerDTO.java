package com.caco.sitedocaco.features.home.dto.request;

import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.constraints.Size;

public record UpdateBannerDTO(
        @Size(max = 255, message = "O título deve ter no máximo 255 caracteres") String title,
        MultipartFile imageFile,
        @Size(max = 255, message = "O link deve ter no máximo 255 caracteres") String targetLink,
        Boolean active
) {}