package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.saas.MovieFeatureAdapter.MovieFeatures;
import com.ugne.movieroulette.saas.TenantRoomDtos.ParticipantPreferences;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Pagrindines I etapo taisykles: zanrai + nuotaika, grupei imamas MIN dalyvio balas. */
@Component
public class TenantScoringRules {
    public boolean fitsDuration(MovieFeatures movie, List<ParticipantPreferences> group) {
        return movie.durationMinutes() > 0 && !group.isEmpty() && group.stream()
                .allMatch(p -> movie.durationMinutes() <= p.maxDuration());
    }

    public int scoreOne(MovieFeatures movie, ParticipantPreferences preference,
                        Set<String> effectiveGenres, int genrePoints, int moodPoints) {
        long matches = effectiveGenres.stream().filter(movie.genres()::contains).count();
        int score = Math.toIntExact(matches) * genrePoints;
        if (!MovieFeatureAdapter.normalize(preference.mood()).isEmpty()
                && MovieFeatureAdapter.normalize(preference.mood()).equals(movie.mood())) {
            score += moodPoints;
        }
        return score;
    }

    public int scoreGroup(MovieFeatures movie, List<ParticipantPreferences> group,
                          List<Set<String>> expandedGenres, int genrePoints, int moodPoints) {
        if (!fitsDuration(movie, group)) return Integer.MIN_VALUE;
        int minimum = Integer.MAX_VALUE;
        for (int i = 0; i < group.size(); i++) {
            minimum = Math.min(minimum,
                    scoreOne(movie, group.get(i), expandedGenres.get(i), genrePoints, moodPoints));
        }
        return minimum;
    }

    public Set<String> genresOf(ParticipantPreferences preference) {
        return preference.genres().stream()
                .map(MovieFeatureAdapter::normalize)
                .filter(s -> !s.isBlank()).collect(Collectors.toSet());
    }
}
