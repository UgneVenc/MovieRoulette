package com.ugne.movieroulette.client;

import com.ugne.movieroulette.model.Movie;
import java.util.List;

public record SearchCriteria(
        List<String> genres,
        String mood,
        int maxDuration,
        List<Movie> selectedMovies
) {
    public SearchCriteria {
        genres = List.copyOf(genres);
        selectedMovies = List.copyOf(selectedMovies);
    }
}
