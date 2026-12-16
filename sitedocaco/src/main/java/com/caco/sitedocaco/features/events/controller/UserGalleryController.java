package com.caco.sitedocaco.features.events.controller;

import com.caco.sitedocaco.features.events.dto.request.ReportGalleryItemDTO;
import com.caco.sitedocaco.features.events.dto.request.StartGalleryVideoDTO;
import com.caco.sitedocaco.features.events.dto.request.SubmitGalleryLinkDTO;
import com.caco.sitedocaco.features.events.dto.request.SubmitGalleryPhotoDTO;
import com.caco.sitedocaco.features.events.dto.response.GallerySubmissionDTO;
import com.caco.sitedocaco.features.events.dto.response.StartGalleryVideoResponseDTO;
import com.caco.sitedocaco.features.events.gallery.GallerySubmissionService;
import com.caco.sitedocaco.features.users.service.UserService;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/** Envio de fotos e vídeos por estudantes para a galeria dos eventos. Tudo passa por moderação antes de aparecer. */
@RestController
@RequestMapping("/private/user")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@RateLimit(capacity = 30, refillTokens = 30)
public class UserGalleryController {

    private final GallerySubmissionService gallery;
    private final UserService userService;

    @PostMapping(value = "/events/{eventId}/gallery", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public GallerySubmissionDTO submitPhoto(@PathVariable UUID eventId,
                                            @Valid @ModelAttribute SubmitGalleryPhotoDTO dto) throws IOException {
        return gallery.submitPhoto(eventId, userService.getCurrentUser(), dto);
    }

    @PostMapping("/events/{eventId}/gallery/links")
    @ResponseStatus(HttpStatus.CREATED)
    public GallerySubmissionDTO submitLink(@PathVariable UUID eventId, @Valid @RequestBody SubmitGalleryLinkDTO dto) {
        return gallery.submitLink(eventId, userService.getCurrentUser(), dto);
    }

    @PostMapping("/events/{eventId}/gallery/videos")
    @ResponseStatus(HttpStatus.CREATED)
    public StartGalleryVideoResponseDTO startVideo(@PathVariable UUID eventId, @Valid @RequestBody StartGalleryVideoDTO dto) {
        return gallery.startVideo(eventId, userService.getCurrentUser(), dto);
    }

    @PostMapping("/gallery/{itemId}/complete")
    public GallerySubmissionDTO completeVideo(@PathVariable UUID itemId) {
        return gallery.completeVideo(itemId, userService.getCurrentUser());
    }

    @GetMapping("/events/{eventId}/gallery/mine")
    public List<GallerySubmissionDTO> listMine(@PathVariable UUID eventId) {
        return gallery.listMine(eventId, userService.getCurrentUser());
    }

    @DeleteMapping("/gallery/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@PathVariable UUID itemId) {
        gallery.withdraw(itemId, userService.getCurrentUser());
    }

    @PostMapping("/gallery/{itemId}/reports")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void report(@PathVariable UUID itemId, @Valid @RequestBody ReportGalleryItemDTO dto) {
        gallery.report(itemId, userService.getCurrentUser(), dto);
    }
}
