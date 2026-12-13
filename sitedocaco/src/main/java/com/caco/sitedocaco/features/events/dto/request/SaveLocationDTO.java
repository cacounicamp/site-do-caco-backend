package com.caco.sitedocaco.features.events.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveLocationDTO(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 255, message = "O nome deve ter no máximo 255 caracteres")
        String name,

        @Size(max = 500, message = "O endereço deve ter no máximo 500 caracteres")
        String address,

        @Size(max = 1000, message = "A URL do mapa deve ter no máximo 1000 caracteres")
        String locationUrl
) {}
