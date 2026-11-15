package com.ugne.movieroulette.controller;

import com.ugne.movieroulette.model.Genre;
import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.service.MovieService;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;
    private static final int PAGE_SIZE = 10;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @GetMapping(produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> getMovies(@RequestParam(defaultValue = "1") int page) {

        List<Movie> movies = movieService.getAllMovies()
                .stream()
                .sorted(Comparator.comparing(Movie::getId))
                .toList();

        int totalPages = Math.max(1, (movies.size() + PAGE_SIZE - 1) / PAGE_SIZE);

        if (page < 1 || page > totalPages) {
            return ResponseEntity.badRequest().body("Neteisingas puslapio numeris.");
        }

        int start = (page - 1) * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, movies.size());

        StringBuilder result = new StringBuilder();

        result.append("\n=== FILMU KATALOGAS ===\n");
        result.append("Puslapis: ")
                .append(page)
                .append("/")
                .append(totalPages)
                .append("\n\n");

        if (movies.isEmpty()) {
            result.append("Filmu katalogas tuscias.\n");
        }

        for (Movie movie : movies.subList(start, end)) {

            String genres = movie.getGenres()
                    .stream()
                    .map(Genre::getName)
                    .sorted()
                    .collect(Collectors.joining(", "));

            result.append(movie.getId())
                    .append(". ")
                    .append(movie.getTitle())
                    .append("\n");

            result.append("   Trukme: ")
                    .append(movie.getDurationMinutes())
                    .append(" min\n");

            result.append("   Nuotaika: ")
                    .append(movie.getMood())
                    .append("\n");

            result.append("   Zanrai: ")
                    .append(genres)
                    .append("\n\n");
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "text/plain;charset=UTF-8"))
                .header("X-Total-Pages",
                        String.valueOf(totalPages))
                .body(result.toString());
    }


    @GetMapping(value = "/search", produces = "application/json")
    public List<Movie> searchMovies(@RequestParam String title) {
        return movieService.searchMovies(title);
    }

}
