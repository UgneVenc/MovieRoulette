package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.model.AppUser;
import com.ugne.movieroulette.model.OrganizationMembership;
import com.ugne.movieroulette.repository.AppUserRepository;
import com.ugne.movieroulette.repository.OrganizationMembershipRepository;
import com.ugne.movieroulette.service.OrganizationAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TenantIdentityService {
    private final OrganizationAccessService access;
    private final AppUserRepository users;
    private final OrganizationMembershipRepository memberships;

    public TenantIdentityService(OrganizationAccessService access,
                                 AppUserRepository users,
                                 OrganizationMembershipRepository memberships) {
        this.access = access;
        this.users = users;
        this.memberships = memberships;
    }

    @Transactional(readOnly = true)
    public long currentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        AppUser user = users.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return user.getId();
    }

    @Transactional(readOnly = true)
    public long selectOrganization(Authentication authentication, Long explicitId) {
        if (explicitId != null) {
            access.requireMember(authentication, explicitId);
            return explicitId;
        }
        long userId = currentUserId(authentication);
        List<OrganizationMembership> available = memberships.findByUser_Id(userId);
        if (available.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Nera organizacijos narystes");
        }
        if (available.size() != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Nurodykite organizationId - paskyra priklauso kelioms organizacijoms");
        }
        long orgId = available.get(0).getOrganization().getId();
        access.requireMember(authentication, orgId);
        return orgId;
    }

    public void requireMember(Authentication authentication, long organizationId) {
        access.requireMember(authentication, organizationId);
    }
}
