package com.caco.sitedocaco.features.events.gallery;

import com.caco.sitedocaco.features.events.dto.request.*;
import com.caco.sitedocaco.features.events.dto.response.GallerySubmissionDTO;
import com.caco.sitedocaco.features.events.dto.response.StartGalleryVideoResponseDTO;
import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem.MediaType;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem.Status;
import com.caco.sitedocaco.features.events.entity.GalleryReport;
import com.caco.sitedocaco.features.events.repository.EventGalleryItemRepository;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.events.repository.GalleryReportRepository;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.image.ImageNormalizer;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import com.caco.sitedocaco.shared.storage.staging.UploadTarget;
import com.caco.sitedocaco.shared.storage.StoredFiles;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/** O lado do estudante na galeria: enviar, acompanhar, retirar e denunciar. */
@Service
@RequiredArgsConstructor
public class GallerySubmissionService {

    /** Envios que ainda ocupam a fila de uma pessoa. */
    private static final Set<Status> OPEN = Set.of(Status.UPLOADING, Status.PROCESSING, Status.PENDING);
    private static final Map<String, String> VIDEO_TYPES = Map.of(
            "video/mp4", "mp4", "video/quicktime", "mov", "video/webm", "webm");
    // Os mesmos formatos que o frontend sabe transformar em player.
    private static final Pattern VIDEO_LINK = Pattern.compile(
            "^https://((www\\.|m\\.)?youtube\\.com/watch\\?(\\S*&)?v=[\\w-]{6,}|youtu\\.be/[\\w-]{6,}|(www\\.)?vimeo\\.com/\\d+)\\S*$",
            Pattern.CASE_INSENSITIVE);
    private static final int THUMBNAIL_SIDE = 480;
    private static final Duration UPLOAD_URL_VALIDITY = Duration.ofHours(1);

    private final EventRepository events;
    private final EventGalleryItemRepository items;
    private final GalleryReportRepository reports;
    private final ObjectProvider<PrivateStorage> privateStorage;
    private final StoredFiles files;
    private final GalleryFiles galleryFiles;
    private final GalleryPreviews previews;
    private final VideoTranscoder transcoder;

    @Value("${app.gallery.max-open-submissions-per-event:20}")
    private int maxOpenPerEvent;

    @Value("${app.gallery.video.max-size-mb:1024}")
    private long maxVideoSizeMb;

    // Sem @Transactional de propósito: tratar a imagem é demorado e não deve segurar uma conexão do banco.
    public GallerySubmissionDTO submitPhoto(UUID eventId, User user, SubmitGalleryPhotoDTO dto) throws IOException {
        Event event = openEvent(eventId, user);
        PrivateStorage storage = storage();

        UploadRequest photo = ImageNormalizer.sanitize(ImageKind.GALLERY_ITEM, UploadRequest.of(dto.image(), ImageKind.GALLERY_ITEM));
        ImageKind.GALLERY_ITEM.validate(photo);
        UploadRequest thumbnail = ImageNormalizer.thumbnail(photo, THUMBNAIL_SIDE);

        String folder = UUID.randomUUID().toString();
        String mediaKey = folder + "/media." + extension(photo);
        String thumbnailKey = folder + "/thumbnail." + extension(thumbnail);
        try {
            put(storage, mediaKey, photo);
            put(storage, thumbnailKey, thumbnail);
            EventGalleryItem item = newItem(event, user, MediaType.IMAGE, Status.PENDING, dto.caption(), Boolean.TRUE.equals(dto.anonymous()));
            item.setPrivateKey(mediaKey);
            item.setPrivateThumbnailKey(thumbnailKey);
            return previews.describe(items.save(item));
        } catch (RuntimeException | IOException e) {
            files.deletePrivateNow(mediaKey);
            files.deletePrivateNow(thumbnailKey);
            throw e;
        }
    }

    @Transactional
    public GallerySubmissionDTO submitLink(UUID eventId, User user, SubmitGalleryLinkDTO dto) {
        Event event = openEvent(eventId, user);
        String url = dto.url().trim();
        if (!VIDEO_LINK.matcher(url).matches()) {
            throw new BusinessRuleException("O link precisa ser de um vídeo do YouTube ou do Vimeo, começando com https://.");
        }
        EventGalleryItem item = newItem(event, user, MediaType.VIDEO, Status.PENDING, dto.caption(), Boolean.TRUE.equals(dto.anonymous()));
        item.setMediaUrl(url);
        return previews.describe(items.save(item));
    }

    @Transactional
    public StartGalleryVideoResponseDTO startVideo(UUID eventId, User user, StartGalleryVideoDTO dto) {
        Event event = openEvent(eventId, user);
        String extension = VIDEO_TYPES.get(dto.contentType());
        if (extension == null) {
            throw new BusinessRuleException("Formato de vídeo não aceito. Envie MP4, MOV ou WebM.");
        }
        if (dto.sizeBytes() > maxVideoSizeMb * 1024 * 1024) {
            throw new BusinessRuleException("O vídeo excede o tamanho máximo de " + describeMb(maxVideoSizeMb) + ".");
        }
        if (!transcoder.isAvailable()) {
            throw new BusinessRuleException("O envio de vídeos não está disponível neste servidor.");
        }
        String key = UUID.randomUUID() + "/original." + extension;
        UploadTarget target = storage().directUpload(key, dto.contentType(), dto.sizeBytes(), UPLOAD_URL_VALIDITY)
                .orElseThrow(() -> new BusinessRuleException("O envio de vídeos não está disponível neste servidor."));

        EventGalleryItem item = newItem(event, user, MediaType.VIDEO, Status.UPLOADING, dto.caption(), Boolean.TRUE.equals(dto.anonymous()));
        item.setPrivateKey(key);
        item.setUploadSizeBytes(dto.sizeBytes());
        return new StartGalleryVideoResponseDTO(items.save(item).getId(), target);
    }

    @Transactional
    public GallerySubmissionDTO completeVideo(UUID itemId, User user) {
        EventGalleryItem item = ownItem(itemId, user);
        if (item.getStatus() != Status.UPLOADING) {
            throw new BusinessRuleException("Este envio não está esperando um arquivo.");
        }
        long received = storage().size(item.getPrivateKey())
                .orElseThrow(() -> new BusinessRuleException("O arquivo do vídeo ainda não foi recebido."));
        if (received != item.getUploadSizeBytes()) {
            throw new BusinessRuleException("O arquivo recebido não tem o tamanho informado.");
        }
        item.setStatus(Status.PROCESSING);
        return previews.describe(item);
    }

    @Transactional(readOnly = true)
    public List<GallerySubmissionDTO> listMine(UUID eventId, User user) {
        return items.findByEventIdAndUploadedByIdOrderByCreatedAtDesc(eventId, user.getId()).stream()
                .map(previews::describe)
                .toList();
    }

    @Transactional
    public void withdraw(UUID itemId, User user) {
        EventGalleryItem item = ownItem(itemId, user);
        galleryFiles.forget(List.of(item));
        item.getEvent().getGalleryItems().remove(item);
        items.delete(item);
    }

    @Transactional
    public void report(UUID itemId, User user, ReportGalleryItemDTO dto) {
        EventGalleryItem item = items.findById(itemId)
                .filter(found -> found.getStatus() == Status.APPROVED)
                .orElseThrow(GallerySubmissionService::notFound);
        if (reports.existsByItemIdAndReporterId(itemId, user.getId())) {
            return; // denunciar de novo não muda nada
        }
        GalleryReport report = new GalleryReport();
        report.setItem(item);
        report.setReporter(user);
        report.setReason(dto.reason().trim());
        reports.save(report);
    }

    private Event openEvent(UUID eventId, User user) {
        Event event = events.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado"));
        if (event.getStartDate().isAfter(LocalDateTime.now())) {
            throw new BusinessRuleException("A galeria deste evento abre quando ele começar.");
        }
        if (items.countByEventIdAndUploadedByIdAndStatusIn(eventId, user.getId(), OPEN) >= maxOpenPerEvent) {
            throw new BusinessRuleException("Você já tem " + maxOpenPerEvent
                    + " envios aguardando neste evento. Espere a moderação ou retire algum.");
        }
        return event;
    }

    /** O item, se for de quem pede. De outra pessoa responde igual a inexistente. */
    private EventGalleryItem ownItem(UUID itemId, User user) {
        return items.findById(itemId)
                .filter(item -> item.getUploadedBy() != null && item.getUploadedBy().getId().equals(user.getId()))
                .orElseThrow(GallerySubmissionService::notFound);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Item da galeria não encontrado");
    }

    private PrivateStorage storage() {
        PrivateStorage storage = privateStorage.getIfAvailable();
        if (storage == null) {
            throw new BusinessRuleException("O envio de arquivos para a galeria não está disponível neste servidor.");
        }
        return storage;
    }

    private static EventGalleryItem newItem(Event event, User user, MediaType type, Status status, String caption, boolean anonymous) {
        EventGalleryItem item = new EventGalleryItem();
        item.setEvent(event);
        item.setUploadedBy(user);
        item.setType(type);
        item.setStatus(status);
        item.setCaption(caption == null || caption.isBlank() ? null : caption.trim());
        item.setAnonymous(anonymous);
        return item;
    }

    private static String describeMb(long mb) {
        return mb % 1024 == 0 ? mb / 1024 + " GB" : mb + " MB";
    }

    private static String extension(UploadRequest file) {
        return "image/png".equals(file.contentType()) ? "png" : "jpg";
    }

    private static void put(PrivateStorage storage, String key, UploadRequest file) throws IOException {
        Path temp = Files.createTempFile("galeria-", ".tmp");
        try {
            Files.write(temp, file.content());
            storage.put(key, temp, file.contentType());
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
