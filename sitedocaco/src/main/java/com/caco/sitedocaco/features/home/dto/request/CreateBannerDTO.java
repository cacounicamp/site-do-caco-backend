package com.caco.sitedocaco.features.home.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

public record CreateBannerDTO(
        @NotBlank @Size(max = 255, message = "O título deve ter no máximo 255 caracteres") String title,
        MultipartFile imageFile,
        @NotBlank @Size(max = 255, message = "O link deve ter no máximo 255 caracteres") String targetLink,
        Boolean active
) {}
