package com.caco.sitedocaco.features.events.dto.response;

import com.caco.sitedocaco.shared.storage.staging.UploadTarget;

import java.util.UUID;

/** Envie o arquivo para {@code upload} e depois chame {@code POST /private/user/gallery/{id}/complete}. */
public record StartGalleryVideoResponseDTO(UUID id, UploadTarget upload) {}
