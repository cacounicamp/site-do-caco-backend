package com.caco.sitedocaco.features.events.gallery;

import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem.Status;
import com.caco.sitedocaco.features.events.repository.EventGalleryItemRepository;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import com.caco.sitedocaco.shared.storage.StoredFiles;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.FileSystemUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Converte os vídeos recebidos, um por vez, e limpa envios que nunca terminaram. A fila é o próprio banco
 * (itens em {@code PROCESSING}), então um reinício da aplicação não perde nada. Supõe uma única instância do backend.
 */
@Slf4j
@Component
public class VideoProcessingJob {

    @Configuration
    @EnableScheduling
    static class Scheduling {
    }

    private final EventGalleryItemRepository items;
    private final ObjectProvider<PrivateStorage> privateStorage;
    private final VideoTranscoder transcoder;
    private final StoredFiles files;
    private final GalleryFiles galleryFiles;
    private final TransactionTemplate transaction;

    public VideoProcessingJob(EventGalleryItemRepository items, ObjectProvider<PrivateStorage> privateStorage,
                              VideoTranscoder transcoder, StoredFiles files, GalleryFiles galleryFiles,
                              PlatformTransactionManager transactionManager) {
        this.items = items;
        this.privateStorage = privateStorage;
        this.transcoder = transcoder;
        this.files = files;
        this.galleryFiles = galleryFiles;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Scheduled(initialDelayString = "${app.gallery.video.initial-delay-ms:15000}", fixedDelay = 10_000)
    public void processPending() {
        PrivateStorage storage = privateStorage.getIfAvailable();
        if (storage == null) return;
        for (EventGalleryItem item : items.findByStatusOrderByCreatedAtAsc(Status.PROCESSING)) {
            process(storage, item);
        }
    }

    private void process(PrivateStorage storage, EventGalleryItem item) {
        String original = item.getPrivateKey();
        String folder = original.substring(0, original.indexOf('/'));
        String mediaKey = folder + "/media.mp4";
        String thumbnailKey = folder + "/thumbnail.jpg";
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("galeria-video-");
            Path input = workDir.resolve("original");
            storage.downloadTo(original, input);
            VideoTranscoder.Result result = transcoder.transcode(input, workDir);
            storage.put(mediaKey, result.video(), "video/mp4");
            storage.put(thumbnailKey, result.thumbnail(), "image/jpeg");

            int updated = transaction.execute(status -> items.finishProcessing(item.getId(), mediaKey, thumbnailKey));
            if (updated == 0) { // retirado enquanto convertia
                files.deletePrivateNow(mediaKey);
                files.deletePrivateNow(thumbnailKey);
            }
            files.deletePrivateNow(original);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // aplicação parando: o item continua na fila
        } catch (VideoTranscoder.InvalidVideoException e) {
            fail(item, e.getMessage(), original, mediaKey, thumbnailKey);
        } catch (Exception e) {
            log.error("Falha ao processar o vídeo {}", item.getId(), e);
            fail(item, "Erro interno ao processar o vídeo. Tente enviar de novo.", original, mediaKey, thumbnailKey);
        } finally {
            if (workDir != null) FileSystemUtils.deleteRecursively(workDir.toFile());
        }
    }

    private void fail(EventGalleryItem item, String reason, String... keys) {
        transaction.executeWithoutResult(status -> items.failProcessing(item.getId(), reason));
        for (String key : keys) files.deletePrivateNow(key);
    }

    /** Vídeos cujo envio foi iniciado e nunca concluído. */
    @Scheduled(initialDelay = 60_000, fixedDelay = 3_600_000)
    public void removeAbandonedUploads() {
        List<EventGalleryItem> abandoned = items.findByStatusAndCreatedAtBefore(Status.UPLOADING, LocalDateTime.now().minusDays(1));
        if (abandoned.isEmpty()) return;
        transaction.executeWithoutResult(status -> {
            galleryFiles.forget(abandoned);
            items.deleteAllByIdInBatch(abandoned.stream().map(EventGalleryItem::getId).toList());
        });
    }
}
