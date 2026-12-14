package com.caco.sitedocaco.features.news.dto.request;

import jakarta.validation.constraints.Pattern;

public record UpdateNewsDTO(
        String title,
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                 message = "Slug deve conter apenas letras minúsculas, números e hífens (sem espaços)")
        String slug,
        String summary,
        String content
) {}
