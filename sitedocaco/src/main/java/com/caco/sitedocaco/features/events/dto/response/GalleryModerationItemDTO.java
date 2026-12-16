package com.caco.sitedocaco.features.events.dto.response;

import java.util.UUID;

/** Um envio na fila de moderação: inclui o evento e quem enviou, mesmo que tenha pedido anonimato. */
public record GalleryModerationItemDTO(
        GallerySubmissionDTO submission,
        UUID eventId,
        String eventTitle,
        UUID uploaderId,
        String uploaderName,
        String uploaderEmail
) {}
