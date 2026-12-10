package com.ugne.movieroulette.repository;

import com.ugne.movieroulette.model.OrganizationSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationSettingsRepository
        extends JpaRepository<OrganizationSettings, Long> {
}
