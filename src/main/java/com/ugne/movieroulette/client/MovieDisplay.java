package com.ugne.movieroulette.client;

import com.ugne.movieroulette.model.Movie;

import java.util.List;

public class MovieDisplay {

    private MovieDisplay() {
    }

    public static void showNumberedMovies(List<Movie> movies) {
        for (int i = 0; i < movies.size(); i++) {
            System.out.println((i + 1) + ". " + formatMovie(movies.get(i)));
        }
    }

    public static void showTitles(List<Movie> movies) {
        if (movies.isEmpty()) {
            System.out.println("Nepasirinkta.");
            return;
        }

        for (Movie movie : movies) {
            System.out.println("- " + movie.getTitle());
        }
    }

    public static void showRecommendations(List<Movie> movies) {
        System.out.println("\n=== MOVIE ROULETTE REKOMENDACIJOS ===");

        if (movies.isEmpty()) {
            System.out.println("Pagal pasirinktus kriterijus filmu nerasta. Pabandykite padidinti maksimalu filmo ilgi.");
            return;
        }

        showNumberedMovies(movies);
    }

    public static void showRandomMovie(Movie movie) {
        if (movie == null) {
            System.out.println("Nepavyko isrinkti filmo.");
            return;
        }

        System.out.println("\n=== MOVIE ROULETTE ===");
        System.out.println("Isrinktas filmas: " + formatMovie(movie));
    }

    private static String formatMovie(Movie movie) {
        return movie.getTitle() + " (" + movie.getDurationMinutes() + " min)";
    }
}
