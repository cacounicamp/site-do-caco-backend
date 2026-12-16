package com.caco.sitedocaco.features.events.dto.response;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

/** Resultado de um item de uma revisão em lote. */
public record GalleryReviewResultDTO(UUID id, boolean success, @Nullable String error) {}
