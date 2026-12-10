package com.ugne.movieroulette.controller;

import com.ugne.movieroulette.repository.OrganizationMembershipRepository;
import com.ugne.movieroulette.saas.TenantIdentityService;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final TenantIdentityService identity;
    private final OrganizationMembershipRepository memberships;

    public AuthController(
            TenantIdentityService identity,
            OrganizationMembershipRepository memberships
    ) {
        this.identity = identity;
        this.memberships = memberships;
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public UserResponse me(Authentication authentication) {

        long userId = identity.currentUserId(authentication);

        List<MembershipResponse> organizations =
                memberships.findByUser_Id(userId)
                        .stream()
                        .map(membership -> new MembershipResponse(
                                membership.getOrganization().getId(),
                                membership.getOrganization().getName(),
                                membership.getRole().name()
                        ))
                        .toList();

        return new UserResponse(
                authentication.getName(),
                organizations
        );
    }

    public record UserResponse(
            String username,
            List<MembershipResponse> organizations
    ) {}

    public record MembershipResponse(
            Long organizationId,
            String organizationName,
            String role
    ) {}
}