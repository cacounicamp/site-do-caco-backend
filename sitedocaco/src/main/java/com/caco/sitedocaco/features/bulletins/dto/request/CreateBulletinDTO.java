package com.caco.sitedocaco.features.bulletins.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateBulletinDTO(
        @NotBlank(message = "O título é obrigatório") @Size(max = 255, message = "O título deve ter no máximo 255 caracteres") String title,
        @NotBlank(message = "O slug é obrigatório")
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                 message = "Slug deve conter apenas letras minúsculas, números e hífens (sem espaços)")
        @Size(max = 255, message = "O slug deve ter no máximo 255 caracteres") String slug,
        @NotBlank(message = "O resumo é obrigatório") @Size(max = 255, message = "O resumo deve ter no máximo 255 caracteres") String summary,
        @NotBlank(message = "O conteúdo é obrigatório") String content
) {}