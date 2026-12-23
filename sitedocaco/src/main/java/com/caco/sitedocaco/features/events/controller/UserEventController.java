package com.caco.sitedocaco.features.events.controller;

import org.springdoc.core.annotations.ParameterObject;
import com.caco.sitedocaco.features.events.dto.request.SaveEventRequestDTO;
import com.caco.sitedocaco.features.events.dto.response.EventSummaryDTO;
import com.caco.sitedocaco.features.events.entity.UserEvent;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import com.caco.sitedocaco.features.events.service.EventService;
import com.caco.sitedocaco.features.users.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/private/user/events")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@RateLimit
public class UserEventController {

    private final EventService eventService;
    private final UserService userService;

    @PostMapping("/{eventId}/save")
    public ResponseEntity<Void> saveEvent(
            @PathVariable UUID eventId,
            @Valid @RequestBody SaveEventRequestDTO dto) {
        eventService.saveEventForUser(eventId, userService.getCurrentUser().getId(), dto.status());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{eventId}/save")
    public ResponseEntity<Void> unsaveEvent(
            @PathVariable UUID eventId) {
        eventService.unsaveEventForUser(eventId, userService.getCurrentUser().getId());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/saved")
    public ResponseEntity<Page<EventSummaryDTO>> getSavedEvents(
            @ParameterObject @PageableDefault(size = 10, sort = "savedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<EventSummaryDTO> events = eventService.getUserSavedEvents(userService.getCurrentUser().getId(), pageable);
        return ResponseEntity.ok(events);
    }

    @GetMapping("/{eventId}/details")
    public ResponseEntity<UserEvent> getUserEventDetails(
            @PathVariable UUID eventId) {
        UserEvent userEvent = eventService.getUserEventDetails(eventId, userService.getCurrentUser().getId());
        return ResponseEntity.ok(userEvent);
    }

    @PutMapping("/{eventId}/status")
    public ResponseEntity<Void> updateParticipationStatus(
            @PathVariable UUID eventId,
            @RequestParam UserEvent.ParticipationStatus status) {
        eventService.updateParticipationStatus(eventId, userService.getCurrentUser().getId(), status);
        return ResponseEntity.ok().build();
    }
}