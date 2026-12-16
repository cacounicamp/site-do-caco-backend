package com.caco.sitedocaco.features.events.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportGalleryItemDTO(@NotBlank @Size(max = 1000) String reason) {}
