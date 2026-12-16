package com.caco.sitedocaco.features.events.gallery;

import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.repository.GalleryReportRepository;
import com.caco.sitedocaco.shared.storage.FileStorage;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;

/** Cuida de apagar os arquivos dos itens de galeria, sempre só depois que o banco confirmou a mudança. */
@Slf4j
@Component
@RequiredArgsConstructor
public class GalleryFiles {

    private final FileStorage fileStorage;
    private final ObjectProvider<PrivateStorage> privateStorage;
    private final GalleryReportRepository reports;

    /** Para itens que vão ser excluídos: remove as denúncias agora e os arquivos depois do commit. */
    public void forget(Collection<EventGalleryItem> items) {
        if (items.isEmpty()) return;
        reports.deleteByItemIds(items.stream().map(EventGalleryItem::getId).toList());
        items.forEach(item -> {
            deletePublicAfterCommit(item.getMediaUrl());
            deletePublicAfterCommit(item.getThumbnailUrl());
            deletePrivateAfterCommit(item.getPrivateKey());
            deletePrivateAfterCommit(item.getPrivateThumbnailKey());
        });
    }

    public void deletePublicAfterCommit(@Nullable String url) {
        if (url != null) afterCommit(() -> deletePublicNow(url));
    }

    public void deletePrivateAfterCommit(@Nullable String key) {
        if (key != null) afterCommit(() -> deletePrivateNow(key));
    }

    /** Se a transação atual for desfeita, apaga o arquivo que acabou de ser publicado. */
    public void deletePublicOnRollback(String url) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) deletePublicNow(url);
            }
        });
    }

    public void deletePrivateNow(@Nullable String key) {
        if (key == null) return;
        try {
            privateStorage.ifAvailable(storage -> storage.delete(key));
        } catch (RuntimeException e) {
            log.warn("Não foi possível apagar o arquivo privado {}", key, e);
        }
    }

    private void deletePublicNow(String url) {
        try {
            fileStorage.delete(url); // ignora URLs que não são do nosso armazenamento (YouTube, por exemplo)
        } catch (RuntimeException e) {
            log.warn("Não foi possível apagar o arquivo público {}", url, e);
        }
    }

    private static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
