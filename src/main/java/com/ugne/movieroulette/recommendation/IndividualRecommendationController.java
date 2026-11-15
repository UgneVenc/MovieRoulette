package com.ugne.movieroulette.recommendation;

import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.room.RoomDtos;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class IndividualRecommendationController {

    private final RecommendationService recommendationService;

    public IndividualRecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @PostMapping("/individual")
    public List<Movie> getIndividualRecommendations(@RequestBody RoomDtos.PreferencesRequest preferences) {

        if (preferences.genres().isEmpty() || preferences.mood() == null
                || preferences.mood().isBlank() || preferences.maxDuration() < 1
                || preferences.maxDuration() > 600) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Neteisingi filmo pageidavimai");
        }

        return recommendationService.getTopRecommendedMovies(preferences);
    }

    @PostMapping("/individual/MovieRoulette")
    public Movie getRandomovie(@RequestBody RoomDtos.PreferencesRequest preferences){
        return recommendationService.getRandomMovie(preferences);
    }
}
