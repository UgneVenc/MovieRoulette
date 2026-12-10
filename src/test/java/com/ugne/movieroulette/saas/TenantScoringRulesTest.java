package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.saas.MovieFeatureAdapter.MovieFeatures;
import com.ugne.movieroulette.saas.TenantRoomDtos.ParticipantPreferences;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TenantScoringRulesTest {
    private final TenantScoringRules rules = new TenantScoringRules();
    private final MovieFeatures comedy = new MovieFeatures(1, 100, "linksma", Set.of("komedija"));
    private final ParticipantPreferences person = new ParticipantPreferences(
            List.of("Komedija"), "Linksma", 120, List.of());

    @Test
    void originalDefaultWeightsGiveFivePoints() {
        assertEquals(5, rules.scoreOne(comedy, person, rules.genresOf(person), 2, 3));
    }

    @Test
    void tenantWeightsActuallyChangeMainAlgorithmResult() {
        assertEquals(5, rules.scoreOne(comedy, person, rules.genresOf(person), 2, 3));
        assertEquals(12, rules.scoreOne(comedy, person, rules.genresOf(person), 7, 5));
        assertEquals(2, rules.scoreOne(comedy, person, rules.genresOf(person), 2, 0));
    }

    @Test
    void groupUsesWorstParticipantScore() {
        ParticipantPreferences personB = new ParticipantPreferences(
                List.of("Veiksmo"), "Itempta", 120, List.of());
        int score = rules.scoreGroup(comedy, List.of(person, personB),
                List.of(rules.genresOf(person), rules.genresOf(personB)), 2, 3);
        assertEquals(0, score);
    }

    @Test
    void exceedingOneParticipantsDurationDisqualifiesMovie() {
        ParticipantPreferences shortTime = new ParticipantPreferences(
                List.of("Komedija"), "Linksma", 60, List.of());
        assertFalse(rules.fitsDuration(comedy, List.of(person, shortTime)));
        assertEquals(Integer.MIN_VALUE, rules.scoreGroup(comedy,
                List.of(person, shortTime), List.of(rules.genresOf(person), rules.genresOf(shortTime)),
                2, 3));
    }

    @Test
    void durationExactlyAtLimitIsAllowed() {
        ParticipantPreferences atLimit = new ParticipantPreferences(
                List.of("Komedija"), "Linksma", 100, List.of());
        assertTrue(rules.fitsDuration(comedy, List.of(atLimit)));
    }
}
