package com.caco.sitedocaco.features.events.gallery;

import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem.Status;
import com.caco.sitedocaco.features.events.repository.EventGalleryItemRepository;
import com.caco.sitedocaco.shared.storage.StorageException;
import com.caco.sitedocaco.shared.storage.StoredFiles;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Falha do armazenamento não é culpa do vídeo: ele espera na fila em vez de ser descartado. */
class VideoProcessingJobTest {

    private static final String ORIGINAL = "pasta/original.mp4";

    private final EventGalleryItemRepository items = mock();
    private final PrivateStorage storage = mock();
    private final StoredFiles files = mock();
    private final EventGalleryItem item = new EventGalleryItem();
    private VideoProcessingJob job;

    @BeforeEach
    void setUp() {
        item.setId(UUID.randomUUID());
        item.setPrivateKey(ORIGINAL);
        item.setCreatedAt(LocalDateTime.now());
        when(items.findByStatusOrderByCreatedAtAsc(Status.PROCESSING)).thenReturn(List.of(item));
        when(storage.size(ORIGINAL)).thenReturn(OptionalLong.of(10));
        ObjectProvider<PrivateStorage> provider = mock();
        when(provider.getIfAvailable()).thenReturn(storage);
        job = new VideoProcessingJob(items, provider, mock(VideoTranscoder.class), files, mock(GalleryFiles.class),
                mock(PlatformTransactionManager.class));
    }

    @Test
    void armazenamentoForaDoArMantemOVideoNaFilaEEsperaParaTentarDeNovo() {
        doThrow(new StorageException("fora do ar")).when(storage).downloadTo(any(), any());

        job.processPending();
        job.processPending(); // ainda dentro da espera

        verify(storage, times(1)).downloadTo(any(), any());
        verify(items, never()).failProcessing(any(), any());
        verify(files, never()).deletePrivateNow(ORIGINAL);
    }

    @Test
    void desisteDepoisDeDoisDias() {
        item.setCreatedAt(LocalDateTime.now().minusDays(3));
        doThrow(new StorageException("fora do ar")).when(storage).downloadTo(any(), any());

        job.processPending();

        verify(items).failProcessing(any(), any());
        verify(files).deletePrivateNow(ORIGINAL);
    }

    @Test
    void originalQueSumiuFalhaNaHora() {
        when(storage.size(ORIGINAL)).thenReturn(OptionalLong.empty());

        job.processPending();

        verify(items).failProcessing(any(), any());
        verify(storage, never()).downloadTo(any(), any());
    }
}
