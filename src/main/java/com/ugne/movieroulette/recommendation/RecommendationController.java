package com.ugne.movieroulette.recommendation;

import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.room.RoomService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final RoomService roomService;

    public RecommendationController(
            RecommendationService recommendationService,
            RoomService roomService
    ) {
        this.recommendationService = recommendationService;
        this.roomService = roomService;
    }

    @GetMapping("/{code}/recommendations")
    public List<Movie> getRecommendations(@PathVariable String code) {

        if (!roomService.allPreferencesSubmitted(code)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ne visi dalyviai pateike pageidavimus"
            );
        }

        return recommendationService.getTopRecommendedMovies(code);
    }

    @GetMapping("/{code}/recommendations/MovieRoulette")
    public Movie getRandomMovie(@PathVariable String code){
        return recommendationService.getRandomMovie(code);
    }
}
