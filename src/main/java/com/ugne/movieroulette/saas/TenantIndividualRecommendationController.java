package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.repository.MovieRepository;
import com.ugne.movieroulette.saas.TenantRoomDtos.PreferencesRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v2")
public class TenantIndividualRecommendationController {
    private final TenantRecommendationsService recommendations;
    private final MovieRepository movies;

    public TenantIndividualRecommendationController(TenantRecommendationsService recommendations,
                                                    MovieRepository movies) {
        this.recommendations = recommendations;
        this.movies = movies;
    }

    @PostMapping("/recommendations/individual")
    public List<Movie> individual(@RequestParam(required = false) Long organizationId,
                                  @Valid @RequestBody PreferencesRequest request, Authentication auth) {
        return recommendations.individual(auth, organizationId, request);
    }

    @PostMapping("/recommendations/individual/MovieRoulette")
    public Movie individualRoulette(@RequestParam(required = false) Long organizationId,
                                    @Valid @RequestBody PreferencesRequest request, Authentication auth) {
        return recommendations.roulette(recommendations.individual(auth, organizationId, request));
    }

    /** Demonstracijai parodo faktinius organizacijos balus, be slaptažodžių. */
    @PostMapping("/recommendations/individual/explain")
    public TenantRecommendationsService.Explanation explainIndividual(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody PreferencesRequest request, Authentication auth) {
        return recommendations.explainIndividual(auth, organizationId, request);
    }

    @GetMapping("/catalog/count")
    public Map<String, Long> count() {
        return Map.of("movies", movies.count());
    }
}
