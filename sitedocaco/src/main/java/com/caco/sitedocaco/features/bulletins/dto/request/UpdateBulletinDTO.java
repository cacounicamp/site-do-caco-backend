package com.caco.sitedocaco.features.bulletins.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateBulletinDTO(
        @Size(max = 255, message = "O título deve ter no máximo 255 caracteres") String title,
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                 message = "Slug deve conter apenas letras minúsculas, números e hífens (sem espaços)")
        @Size(max = 255, message = "O slug deve ter no máximo 255 caracteres") String slug,
        @Size(max = 255, message = "O resumo deve ter no máximo 255 caracteres") String summary,
        String content
) {}
