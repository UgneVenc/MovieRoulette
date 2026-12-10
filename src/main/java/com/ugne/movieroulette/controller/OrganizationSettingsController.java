package com.ugne.movieroulette.controller;

import com.ugne.movieroulette.model.OrganizationSettings;
import com.ugne.movieroulette.repository.OrganizationSettingsRepository;
import com.ugne.movieroulette.service.OrganizationAccessService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/organizations/{organizationId}/settings")
public class OrganizationSettingsController {

    private final OrganizationSettingsRepository settingsRepository;
    private final OrganizationAccessService accessService;

    public OrganizationSettingsController(
            OrganizationSettingsRepository settingsRepository,
            OrganizationAccessService accessService
    ) {
        this.settingsRepository = settingsRepository;
        this.accessService = accessService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public SettingsResponse getSettings(
            @PathVariable Long organizationId,
            Authentication authentication
    ) {
        accessService.requireMember(authentication, organizationId);
        return toResponse(findSettings(organizationId));
    }

    @PutMapping
    @Transactional
    public SettingsResponse updateSettings(
            @PathVariable Long organizationId,
            Authentication authentication,
            @Valid @RequestBody UpdateSettingsRequest request
    ) {
        accessService.requireAdmin(authentication, organizationId);
        OrganizationSettings settings = findSettings(organizationId);
        settings.setGenrePoints(request.genrePoints());
        settings.setMoodPoints(request.moodPoints());
        return toResponse(settingsRepository.save(settings));
    }

    private OrganizationSettings findSettings(Long organizationId) {
        return settingsRepository.findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organizacijos nustatymai nerasti"));
    }

    private SettingsResponse toResponse(OrganizationSettings settings) {
        return new SettingsResponse(settings.getOrganizationId(),
                settings.getGenrePoints(), settings.getMoodPoints());
    }

    public record UpdateSettingsRequest(@Min(0) @Max(10) int genrePoints,
                                        @Min(0) @Max(10) int moodPoints) {
    }

    public record SettingsResponse(Long organizationId, int genrePoints, int moodPoints) {
    }
}
