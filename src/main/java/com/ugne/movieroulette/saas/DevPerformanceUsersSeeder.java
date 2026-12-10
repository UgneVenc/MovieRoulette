package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.model.AppUser;
import com.ugne.movieroulette.model.Organization;
import com.ugne.movieroulette.model.OrganizationMembership;
import com.ugne.movieroulette.model.OrganizationRole;
import com.ugne.movieroulette.repository.AppUserRepository;
import com.ugne.movieroulette.repository.OrganizationMembershipRepository;
import com.ugne.movieroulette.repository.OrganizationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Tik lokaliai / demo aplinkai, kai MOVIE_PERF_USERS=true. */
@Component
@Profile("dev")
@ConditionalOnProperty(name = "MOVIE_PERF_USERS", havingValue = "true")
public class DevPerformanceUsersSeeder implements CommandLineRunner {
    private final OrganizationRepository organizations;
    private final AppUserRepository users;
    private final OrganizationMembershipRepository memberships;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DevPerformanceUsersSeeder(OrganizationRepository organizations,
                                     AppUserRepository users,
                                     OrganizationMembershipRepository memberships,
                                     PasswordEncoder passwordEncoder,
                                     @Value("${MOVIE_DEMO_PASSWORD:}") String demoPassword) {
        this.organizations = organizations;
        this.users = users;
        this.memberships = memberships;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (demoPassword.isBlank()) throw new IllegalStateException("Nurodyk MOVIE_DEMO_PASSWORD");
        Organization organization = organizations.findByName("Organizacija A")
                .orElseThrow(() -> new IllegalStateException("Nerasta Organizacija A"));
        for (int i = 1; i <= 10; i++) {
            String username = "orgA_perf" + String.format("%02d", i);
            AppUser user = users.findByUsername(username)
                    .orElseGet(() -> users.save(
                            new AppUser(username, passwordEncoder.encode(demoPassword))));
            if (memberships.findByUser_IdAndOrganization_Id(user.getId(), organization.getId()).isEmpty()) {
                memberships.save(new OrganizationMembership(organization, user, OrganizationRole.MEMBER));
            }
        }
        System.out.println("Sukurta 10 testiniu paskyru orgA_perf01..10 (tik dev perf profilis)");
    }
}
