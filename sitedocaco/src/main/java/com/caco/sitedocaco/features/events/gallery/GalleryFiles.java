package com.caco.sitedocaco.features.events.gallery;

import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.repository.GalleryReportRepository;
import com.caco.sitedocaco.shared.storage.StoredFiles;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;

/** O que acompanha a exclusão de itens da galeria: as denúncias e os arquivos. */
@Component
@RequiredArgsConstructor
public class GalleryFiles {

    private final StoredFiles files;
    private final GalleryReportRepository reports;

    /** Para itens que vão ser excluídos: remove as denúncias agora e os arquivos depois do commit. */
    public void forget(Collection<EventGalleryItem> items) {
        if (items.isEmpty()) return;
        reports.deleteByItemIds(items.stream().map(EventGalleryItem::getId).toList());
        items.forEach(item -> {
            files.deletePublicAfterCommit(item.getMediaUrl());
            files.deletePublicAfterCommit(item.getThumbnailUrl());
            files.deletePrivateAfterCommit(item.getPrivateKey());
            files.deletePrivateAfterCommit(item.getPrivateThumbnailKey());
        });
    }
}
