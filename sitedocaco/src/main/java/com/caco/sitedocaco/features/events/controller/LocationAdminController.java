package com.caco.sitedocaco.features.events.controller;

import com.caco.sitedocaco.features.events.dto.request.SaveLocationDTO;
import com.caco.sitedocaco.features.events.dto.response.LocationDTO;
import com.caco.sitedocaco.features.events.service.LocationService;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/admin/locations")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@RateLimit(capacity = 120, refillTokens = 120)
public class LocationAdminController {

    private final LocationService locationService;

    @GetMapping
    public ResponseEntity<List<LocationDTO>> list() {
        return ResponseEntity.ok(locationService.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<LocationDTO> create(@Valid @RequestBody SaveLocationDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.create(dto));
    }

    @PutMapping("/{locationId}")
    public ResponseEntity<LocationDTO> update(@PathVariable UUID locationId, @Valid @RequestBody SaveLocationDTO dto) {
        return ResponseEntity.ok(locationService.update(locationId, dto));
    }

    @DeleteMapping("/{locationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID locationId) {
        locationService.delete(locationId);
    }
}
