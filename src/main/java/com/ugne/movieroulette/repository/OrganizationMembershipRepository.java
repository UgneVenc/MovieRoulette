package com.ugne.movieroulette.repository;

import com.ugne.movieroulette.model.OrganizationMembership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrganizationMembershipRepository
        extends JpaRepository<OrganizationMembership, Long> {

    List<OrganizationMembership> findByUser_Id(Long userId);

    List<OrganizationMembership> findByOrganization_Id(Long organizationId);

    Optional<OrganizationMembership> findByUser_IdAndOrganization_Id(
            Long userId,
            Long organizationId
    );
}
