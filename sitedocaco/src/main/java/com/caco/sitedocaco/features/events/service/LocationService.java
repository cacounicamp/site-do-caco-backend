package com.caco.sitedocaco.features.events.service;

import com.caco.sitedocaco.features.events.dto.request.SaveLocationDTO;
import com.caco.sitedocaco.features.events.dto.response.LocationDTO;
import com.caco.sitedocaco.features.events.entity.Location;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.events.repository.LocationRepository;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LocationService {

    private final LocationRepository locationRepository;
    private final EventRepository eventRepository;

    @Transactional(readOnly = true)
    public Location getLocation(UUID locationId) {
        return locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Local não encontrado."));
    }

    @Transactional(readOnly = true)
    public List<LocationDTO> list() {
        return locationRepository.findAllByOrderByNameAsc().stream()
                .map(LocationDTO::fromEntity)
                .toList();
    }

    @Transactional
    public LocationDTO create(SaveLocationDTO dto) {
        return save(new Location(), dto);
    }

    @Transactional
    public LocationDTO update(UUID locationId, SaveLocationDTO dto) {
        return save(getLocation(locationId), dto);
    }

    @Transactional
    public void delete(UUID locationId) {
        Location location = getLocation(locationId);
        if (eventRepository.existsByLocation(location)) {
            throw new BusinessRuleException("Este local é usado por eventos e não pode ser excluído.");
        }
        locationRepository.delete(location);
    }

    private LocationDTO save(Location location, SaveLocationDTO dto) {
        location.setName(dto.name().strip());
        location.setAddress(dto.address());
        location.setLocationUrl(dto.locationUrl());
        return LocationDTO.fromEntity(locationRepository.save(location));
    }
}
