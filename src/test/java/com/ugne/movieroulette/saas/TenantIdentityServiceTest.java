package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.model.AppUser;
import com.ugne.movieroulette.model.Organization;
import com.ugne.movieroulette.model.OrganizationMembership;
import com.ugne.movieroulette.repository.AppUserRepository;
import com.ugne.movieroulette.repository.OrganizationMembershipRepository;
import com.ugne.movieroulette.service.OrganizationAccessService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TenantIdentityServiceTest {
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final OrganizationMembershipRepository memberships = mock(OrganizationMembershipRepository.class);
    private final OrganizationAccessService access = mock(OrganizationAccessService.class);
    private final TenantIdentityService identity = new TenantIdentityService(access, users, memberships);
    private final UsernamePasswordAuthenticationToken auth =
            new UsernamePasswordAuthenticationToken("orgA_member", "", List.of());

    @Test
    void oneOrganizationCanBeSelectedWithoutUrlParameter() {
        AppUser user = mock(AppUser.class);
        Organization organization = mock(Organization.class);
        OrganizationMembership membership = mock(OrganizationMembership.class);
        when(user.getId()).thenReturn(3L);
        when(organization.getId()).thenReturn(1L);
        when(membership.getOrganization()).thenReturn(organization);
        when(users.findByUsername("orgA_member")).thenReturn(Optional.of(user));
        when(memberships.findByUser_Id(3L)).thenReturn(List.of(membership));
        assertEquals(1L, identity.selectOrganization(auth, null));
        verify(access).requireMember(auth, 1L);
    }

    @Test
    void explicitTenantIdMustStillPassDatabaseMembershipCheck() {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN))
                .when(access).requireMember(auth, 2L);
        ResponseStatusException forbidden = assertThrows(ResponseStatusException.class,
                () -> identity.selectOrganization(auth, 2L));
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());
    }
}
