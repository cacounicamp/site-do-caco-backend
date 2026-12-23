package com.caco.sitedocaco.features.events.service;

import com.caco.sitedocaco.features.events.dto.request.CreateEventDTO;
import com.caco.sitedocaco.features.events.dto.request.CreateGalleryItemDTO;
import com.caco.sitedocaco.features.events.dto.request.UpdateEventDTO;
import com.caco.sitedocaco.features.events.dto.request.UpdateGalleryItemDTO;
import com.caco.sitedocaco.features.events.dto.response.EventGalleryItemDTO;
import com.caco.sitedocaco.features.events.dto.response.EventResponseDTO;
import com.caco.sitedocaco.features.events.dto.response.EventSummaryDTO;
import com.caco.sitedocaco.features.users.service.UserService;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.UserEvent;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import com.caco.sitedocaco.features.events.gallery.GalleryFiles;
import com.caco.sitedocaco.features.events.repository.EventGalleryItemRepository;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.events.repository.UserEventRepository;
import com.caco.sitedocaco.shared.storage.FileStorage;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import com.caco.sitedocaco.features.stickers.repository.StickerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final EventGalleryItemRepository galleryItemRepository;
    private final UserEventRepository userEventRepository;
    private final UserService userService;
    private final FileStorage fileStorage;
    private final LocationService locationService;
    private final GalleryFiles galleryFiles;
    private final StickerRepository stickerRepository;
    private final TransactionTemplate transaction;

    @Transactional(readOnly = true)
    public Event getEvent(UUID eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado."));
    }

    // ========== MÉTODOS PÚBLICOS ==========

    @Transactional(readOnly = true)
    public Page<EventSummaryDTO> getUpcomingEvents(Pageable pageable) {
        LocalDateTime now = LocalDateTime.now();
        Page<Event> events = eventRepository.findUpcomingEvents(now, pageable);
        return events.map(EventSummaryDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<EventSummaryDTO> getPastEvents(Pageable pageable) {
        LocalDateTime now = LocalDateTime.now();
        Page<Event> events = eventRepository.findPastEvents(now, pageable);
        return events.map(EventSummaryDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public EventResponseDTO getEventById(UUID eventId, UUID userId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado"));
        return describe(event, userId);
    }

    @Transactional(readOnly = true)
    public Page<EventSummaryDTO> getEventsByMonthWithMargin(int year, int month, Pageable pageable) {
        // Cria YearMonth para o mês especificado
        YearMonth yearMonth = YearMonth.of(year, month);

        // Primeiro dia do mês
        LocalDate firstDayOfMonth = yearMonth.atDay(1);

        // Último dia do mês
        LocalDate lastDayOfMonth = yearMonth.atEndOfMonth();

        // Calcula as datas com margem (7 dias antes e depois)
        LocalDateTime startDateWithMargin = firstDayOfMonth.minusDays(7).atStartOfDay();
        LocalDateTime endDateWithMargin = lastDayOfMonth.plusDays(7).atTime(23, 59, 59);

        // Busca eventos que ocorrem dentro deste intervalo
        Page<Event> events = eventRepository.findEventsByDateRange(
                startDateWithMargin,
                endDateWithMargin,
                pageable
        );

        return events.map(EventSummaryDTO::fromEntity);
    }

    // ========== MÉTODOS PRIVADOS ==========

    @Transactional(readOnly = true)
    public Page<EventSummaryDTO> getUserSavedEvents(UUID userId, Pageable pageable) {
        User user = userService.getUserById(userId);

        // Usar o método com paginação e ordenação correta
        Page<UserEvent> userEvents = userEventRepository.findByUserOrderBySavedAtDesc(user, pageable);

        // Converter para EventSummaryDTO
        return userEvents.map(userEvent -> EventSummaryDTO.fromEntity(userEvent.getEvent()));
    }

    @Transactional(readOnly = true)
    public UserEvent getUserEventDetails(UUID eventId, UUID userId) {
        User user = userService.getUserById(userId);
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado"));

        return userEventRepository.findByUserAndEvent(user, event)
                .orElseThrow(() -> new ResourceNotFoundException("Participação não encontrada"));
    }

    // Sem @Transactional: em cliques simultâneos, quem perde a corrida tenta de novo numa transação nova e atualiza a
    // participação que a outra requisição acabou de gravar.
    public void saveEventForUser(UUID eventId, UUID userId, UserEvent.ParticipationStatus status) {
        try {
            transaction.executeWithoutResult(tx -> saveParticipation(eventId, userId, status));
        } catch (DataIntegrityViolationException e) {
            transaction.executeWithoutResult(tx -> saveParticipation(eventId, userId, status));
        }
    }

    private void saveParticipation(UUID eventId, UUID userId, UserEvent.ParticipationStatus status) {
        User user = userService.getUserById(userId);
        Event event = getEvent(eventId);

        UserEvent userEvent = userEventRepository.findByUserAndEvent(user, event).orElseGet(() -> {
            UserEvent created = new UserEvent();
            created.setUser(user);
            created.setEvent(event);
            return created;
        });
        userEvent.setStatus(status);
        userEventRepository.save(userEvent);
    }

    @Transactional
    public void unsaveEventForUser(UUID eventId, UUID userId) {
        User user = userService.getUserById(userId);
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado"));

        userEventRepository.deleteByUserAndEvent(user, event);
    }

    @Transactional
    public void updateParticipationStatus(UUID eventId, UUID userId, UserEvent.ParticipationStatus status) {
        User user = userService.getUserById(userId);
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado"));

        UserEvent userEvent = userEventRepository.findByUserAndEvent(user, event)
                .orElseThrow(() -> new ResourceNotFoundException("Participação não encontrada"));

        userEvent.setStatus(status);
        userEventRepository.save(userEvent);
    }

    // ========== MÉTODOS ADMIN ==========

    @Transactional
    public Event createEvent(CreateEventDTO dto) throws IOException {
        validateEventDates(dto.startDate(), dto.endDate());
        requireFreeSlug(dto.slug());

        Event event = new Event();
        event.setTitle(dto.title());
        event.setSlug(dto.slug());
        event.setDescription(dto.description());
        event.setStartDate(dto.startDate());
        event.setEndDate(dto.endDate());
        if (dto.locationId() != null) event.setLocation(locationService.getLocation(dto.locationId()));

        String coverImageUrl = null;
        if( dto.coverImage() != null)
            coverImageUrl = fileStorage.store(UploadRequest.of(dto.coverImage(), ImageKind.EVENT_COVER)).url();

        event.setCoverImage(coverImageUrl);
        event.setImportance(dto.importance());

        return eventRepository.save(event);
    }

    @Transactional
    public Event updateEvent(UUID eventId, UpdateEventDTO dto) throws IOException {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado"));

        // Quando só uma das datas muda, a outra é a que já estava no evento.
        validateEventDates(dto.startDate() != null ? dto.startDate() : event.getStartDate(),
                dto.endDate() != null ? dto.endDate() : event.getEndDate());

        if (dto.title() != null) event.setTitle(dto.title());
        if (dto.slug() != null && !dto.slug().equals(event.getSlug())) {
            requireFreeSlug(dto.slug());
            event.setSlug(dto.slug());
        }
        if (dto.description() != null) event.setDescription(dto.description());
        if (dto.startDate() != null) event.setStartDate(dto.startDate());
        if (dto.endDate() != null) event.setEndDate(dto.endDate());
        if (dto.removeLocation() != null && dto.removeLocation()) event.setLocation(null);
        if (dto.locationId() != null) event.setLocation(locationService.getLocation(dto.locationId()));
        if (dto.removeCoverImage() != null && dto.removeCoverImage()) event.setCoverImage(null);
        if (dto.coverImage() != null) {
            String coverImageUrl = fileStorage.store(UploadRequest.of(dto.coverImage(), ImageKind.EVENT_COVER)).url();
            fileStorage.delete(event.getCoverImage()); // Deletes old before setting new.
            event.setCoverImage(coverImageUrl);
        }
        if (dto.importance() != null) event.setImportance(dto.importance());


        return eventRepository.save(event);
    }

    @Transactional
    public void deleteEvent(UUID eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado"));

        galleryFiles.forget(galleryItemRepository.findByEventId(eventId));
        galleryFiles.deletePublicAfterCommit(event.getCoverImage());
        userEventRepository.deleteByEventId(eventId);
        stickerRepository.detachFromEvent(eventId); // os adesivos continuam com quem os ganhou
        eventRepository.delete(event);
    }

    // ========== GALLERY MANAGEMENT ==========

    @Transactional
    public EventGalleryItemDTO createGalleryItem(UUID eventId, CreateGalleryItemDTO dto) throws IOException {
        // Validar DTO
        dto.validate();

        // Verificar se o evento existe
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado"));

        EventGalleryItem galleryItem = new EventGalleryItem();
        galleryItem.setEvent(event);
        galleryItem.setType(dto.type());
        galleryItem.setCaption(dto.caption());

        // Se recebeu multipart, fazer upload da imagem
        if (dto.image() != null) {
            String uploadedUrl = fileStorage.store(UploadRequest.of(dto.image(), ImageKind.GALLERY_ITEM)).url();
            galleryItem.setMediaUrl(uploadedUrl);
        } else {
            // Se recebeu URL direta
            galleryItem.setMediaUrl(dto.mediaUrl());
        }

        EventGalleryItem saved = galleryItemRepository.save(galleryItem);
        return EventGalleryItemDTO.fromEntity(saved);
    }

    @Transactional
    public EventGalleryItemDTO updateGalleryItem(UUID eventId, UUID itemId, UpdateGalleryItemDTO dto) {
        // Verificar se o evento existe
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Evento não encontrado");
        }

        // Buscar item da galeria
        EventGalleryItem galleryItem = galleryItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item da galeria não encontrado"));

        // Verificar se o item pertence ao evento
        if (!galleryItem.getEvent().getId().equals(eventId)) {
            throw new BusinessRuleException("Item da galeria não pertence ao evento especificado");
        }

        // Atualizar apenas a legenda
        if (dto.caption() != null) {
            galleryItem.setCaption(dto.caption());
        }

        EventGalleryItem saved = galleryItemRepository.save(galleryItem);
        return EventGalleryItemDTO.fromEntity(saved);
    }

    @Transactional
    public void deleteGalleryItem(UUID eventId, UUID itemId) {
        // Verificar se o evento existe
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Evento não encontrado");
        }

        // Buscar item da galeria
        EventGalleryItem galleryItem = galleryItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item da galeria não encontrado"));

        // Verificar se o item pertence ao evento
        if (!galleryItem.getEvent().getId().equals(eventId)) {
            throw new BusinessRuleException("Item da galeria não pertence ao evento especificado");
        }

        galleryFiles.forget(List.of(galleryItem));
        galleryItem.getEvent().getGalleryItems().remove(galleryItem);
        galleryItemRepository.delete(galleryItem);
    }

    // ========== MÉTODOS AUXILIARES ==========

    private void requireFreeSlug(String slug) {
        if (eventRepository.existsBySlug(slug)) {
            throw new BusinessRuleException("Já existe um evento com este slug: " + slug);
        }
    }

    private void validateEventDates(LocalDateTime startDate, LocalDateTime endDate) {
        if (endDate.isBefore(startDate)) {
            throw new BusinessRuleException("A data de término deve ser após a data de início");
        }
    }

    @Transactional(readOnly = true)
    public EventResponseDTO getEventBySlug(String slug, UUID userId) {
        Event event = eventRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado"));
        return describe(event, userId);
    }

    private EventResponseDTO describe(Event event, UUID userId) {
        // Participação de quem pediu, se fez login
        UserEvent.ParticipationStatus userStatus = null;
        if (userId != null) {
            Optional<UserEvent> userEvent = userEventRepository.findByUserAndEvent(
                    userService.getUserById(userId),
                    event
            );
            userStatus = userEvent.map(UserEvent::getStatus).orElse(null);
        }

        // Buscar galeria
        List<EventGalleryItem> galleryItems = galleryItemRepository.findApprovedByEventId(event.getId());
        List<EventGalleryItemDTO> gallery = galleryItems.stream()
                .map(EventGalleryItemDTO::fromEntity)
                .toList();

        return EventResponseDTO.fromEntity(event, gallery, userStatus);
    }
}
