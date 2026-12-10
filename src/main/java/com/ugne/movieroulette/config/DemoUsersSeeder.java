package com.ugne.movieroulette.config;

import com.ugne.movieroulette.model.AppUser;
import com.ugne.movieroulette.model.Organization;
import com.ugne.movieroulette.model.OrganizationMembership;
import com.ugne.movieroulette.model.OrganizationRole;
import com.ugne.movieroulette.repository.AppUserRepository;
import com.ugne.movieroulette.repository.OrganizationMembershipRepository;
import com.ugne.movieroulette.repository.OrganizationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev") // Nepaleidziama be aktyvaus 'dev' profilio.
public class DemoUsersSeeder implements CommandLineRunner {

    private final OrganizationRepository organizations;
    private final AppUserRepository users;
    private final OrganizationMembershipRepository memberships;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoUsersSeeder(
            OrganizationRepository organizations,
            AppUserRepository users,
            OrganizationMembershipRepository memberships,
            PasswordEncoder passwordEncoder,
            @Value("${MOVIE_DEMO_PASSWORD:}") String demoPassword
    ) {
        this.organizations = organizations;
        this.users = users;
        this.memberships = memberships;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (demoPassword.isBlank()) {
            throw new IllegalStateException("Dev profiliui nustatyk MOVIE_DEMO_PASSWORD aplinkos kintamaji");
        }
        Organization a = organizations.findByName("Organizacija A")
                .orElseThrow(() -> new IllegalStateException("Nerasta Organizacija A"));
        Organization b = organizations.findByName("Organizacija B")
                .orElseThrow(() -> new IllegalStateException("Nerasta Organizacija B"));

        ensureUser("orgA_admin", a, OrganizationRole.ADMIN);
        ensureUser("orgA_member", a, OrganizationRole.MEMBER);
        ensureUser("orgB_admin", b, OrganizationRole.ADMIN);
        ensureUser("orgB_member", b, OrganizationRole.MEMBER);
        System.out.println("Dev naudotojai sukurti (arba jau egzistavo).");
    }

    private void ensureUser(String username, Organization organization, OrganizationRole role) {
        AppUser user = users.findByUsername(username)
                .orElseGet(() -> users.save(
                        new AppUser(username, passwordEncoder.encode(demoPassword))));
        if (memberships.findByUser_IdAndOrganization_Id(
                user.getId(), organization.getId()).isEmpty()) {
            memberships.save(new OrganizationMembership(organization, user, role));
        }
    }
}
