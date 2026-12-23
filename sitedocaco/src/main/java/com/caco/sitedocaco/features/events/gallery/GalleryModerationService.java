package com.caco.sitedocaco.features.events.gallery;

import com.caco.sitedocaco.features.events.dto.request.ReviewGalleryItemsDTO.Decision;
import com.caco.sitedocaco.features.events.dto.response.GalleryModerationItemDTO;
import com.caco.sitedocaco.features.events.dto.response.GalleryReportDTO;
import com.caco.sitedocaco.features.events.dto.response.GalleryReviewResultDTO;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem.Status;
import com.caco.sitedocaco.features.events.repository.EventGalleryItemRepository;
import com.caco.sitedocaco.features.events.repository.GalleryReportRepository;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import com.caco.sitedocaco.shared.storage.StoredFiles;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

/** O lado do admin: fila de pendentes, aprovação ou recusa, e denúncias. */
@Slf4j
@Service
public class GalleryModerationService {

    private final EventGalleryItemRepository items;
    private final GalleryReportRepository reports;
    private final ObjectProvider<PrivateStorage> privateStorage;
    private final StoredFiles files;
    private final GalleryPreviews previews;
    private final TransactionTemplate transaction;

    public GalleryModerationService(EventGalleryItemRepository items, GalleryReportRepository reports,
                                    ObjectProvider<PrivateStorage> privateStorage, StoredFiles files,
                                    GalleryPreviews previews, PlatformTransactionManager transactionManager) {
        this.items = items;
        this.reports = reports;
        this.privateStorage = privateStorage;
        this.files = files;
        this.previews = previews;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Transactional(readOnly = true)
    public Page<GalleryModerationItemDTO> pending(Pageable pageable) {
        return items.findByStatusOrderByCreatedAtAsc(Status.PENDING, pageable)
                .map(item -> new GalleryModerationItemDTO(previews.describe(item),
                        item.getEvent().getId(), item.getEvent().getTitle(),
                        item.getUploadedBy().getId(), item.getUploadedBy().getUsername(), item.getUploadedBy().getEmail()));
    }

    /** Cada item tem a própria transação: a falha de um não desfaz os outros. */
    public List<GalleryReviewResultDTO> review(List<UUID> ids, Decision decision) {
        return ids.stream().distinct().map(id -> {
            try {
                transaction.executeWithoutResult(status -> review(id, decision));
                return new GalleryReviewResultDTO(id, true, null);
            } catch (BusinessRuleException | ResourceNotFoundException e) {
                return new GalleryReviewResultDTO(id, false, e.getMessage());
            } catch (RuntimeException e) {
                log.error("Falha ao revisar o item de galeria {}", id, e);
                return new GalleryReviewResultDTO(id, false, "Erro interno ao processar o item. Tente novamente.");
            }
        }).toList();
    }

    private void review(UUID id, Decision decision) {
        EventGalleryItem item = items.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item da galeria não encontrado"));
        if (item.getStatus() != Status.PENDING) {
            throw new BusinessRuleException("Este item não está aguardando moderação.");
        }
        String mediaKey = item.getPrivateKey();
        String thumbnailKey = item.getPrivateThumbnailKey();

        if (decision == Decision.APPROVE) {
            if (mediaKey != null) item.setMediaUrl(publish(mediaKey)); // links já têm mediaUrl
            if (thumbnailKey != null) item.setThumbnailUrl(publish(thumbnailKey));
            item.setStatus(Status.APPROVED);
        } else {
            item.setMediaUrl(null);
            item.setStatus(Status.REJECTED);
        }
        item.setPrivateKey(null);
        item.setPrivateThumbnailKey(null);
        files.deletePrivateAfterCommit(mediaKey);
        files.deletePrivateAfterCommit(thumbnailKey);
    }

    private String publish(String key) {
        PrivateStorage storage = privateStorage.getIfAvailable();
        if (storage == null) {
            throw new BusinessRuleException("O armazenamento da galeria não está disponível neste servidor.");
        }
        String extension = key.substring(key.lastIndexOf('.') + 1);
        String url = storage.publish(key, "gallery-item/" + UUID.randomUUID() + "." + extension, GalleryMediaTypes.of(key));
        files.deletePublicOnRollback(url);
        return url;
    }

    @Transactional(readOnly = true)
    public Page<GalleryReportDTO> reports(Pageable pageable) {
        return reports.findAllByOrderByCreatedAtAsc(pageable).map(GalleryReportDTO::fromEntity);
    }

    @Transactional
    public void dismissReport(UUID reportId) {
        if (!reports.existsById(reportId)) {
            throw new ResourceNotFoundException("Denúncia não encontrada");
        }
        reports.deleteById(reportId);
    }
}
