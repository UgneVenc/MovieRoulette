package com.ugne.movieroulette.service;

import com.ugne.movieroulette.model.AppUser;
import com.ugne.movieroulette.model.OrganizationMembership;
import com.ugne.movieroulette.model.OrganizationRole;
import com.ugne.movieroulette.repository.AppUserRepository;
import com.ugne.movieroulette.repository.OrganizationMembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrganizationAccessService {

    private final AppUserRepository appUserRepository;
    private final OrganizationMembershipRepository membershipRepository;

    public OrganizationAccessService(
            AppUserRepository appUserRepository,
            OrganizationMembershipRepository membershipRepository
    ) {
        this.appUserRepository = appUserRepository;
        this.membershipRepository = membershipRepository;
    }

    // Naudotojo ID imame is autentifikuoto vartotojo, NE is HTTP body ar URL.
    public OrganizationMembership requireMember(Authentication authentication, Long organizationId) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        AppUser user = appUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        return membershipRepository.findByUser_IdAndOrganization_Id(user.getId(), organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nera teisiu pasiekti sios organizacijos"));
    }

    public void requireAdmin(Authentication authentication, Long organizationId) {
        OrganizationMembership membership = requireMember(authentication, organizationId);
        if (membership.getRole() != OrganizationRole.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Siam veiksmui reikia ADMIN roles");
        }
    }
}
