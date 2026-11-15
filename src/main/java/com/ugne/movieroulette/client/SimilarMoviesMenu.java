package com.ugne.movieroulette.client;

import com.ugne.movieroulette.model.Movie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SimilarMoviesMenu {

    private final ConsoleInput input;
    private final MovieApiClient apiClient;

    public SimilarMoviesMenu(ConsoleInput input, MovieApiClient apiClient) {
        this.input = input;
        this.apiClient = apiClient;
    }

    public List<Movie> selectMovies() {
        while (true) {
            System.out.println("\n=== PATIKUSIU FILMU PASIRINKIMAS ===");
            System.out.println("Iveskite 0, jei nenorite rinktis filmu.");

            String text = input.readText("Filmu pavadinimai (atskirti kableliais): ");

            if (text.equals("0")) {
                return new ArrayList<>();
            }

            Set<String> titles = parseTitles(text);

            if (titles.isEmpty()) {
                System.out.println("Iveskite bent viena filmo pavadinima.");
                continue;
            }

            List<Movie> foundMovies = findMovies(titles);

            if (foundMovies == null) {
                System.out.println("Nepavyko atlikti filmu paieskos.");
                return new ArrayList<>();
            }

            if (foundMovies.isEmpty()) {
                System.out.println("Filmu nerasta. Bandykite dar karta.");
                continue;
            }

            System.out.println("\n=== RASTI FILMAI ===");
            MovieDisplay.showNumberedMovies(foundMovies);

            List<Movie> selectedMovies = chooseMovies(foundMovies);

            if (selectedMovies != null) {
                return selectedMovies;
            }
        }
    }

    private Set<String> parseTitles(String text) {
        Set<String> titles = new LinkedHashSet<>();

        for (String part : text.split(",")) {
            String title = part.trim();

            if (!title.isEmpty()) {
                titles.add(title);
            }
        }

        return titles;
    }

    private List<Movie> findMovies(Set<String> titles) {
        Map<Long, Movie> foundMovies = new LinkedHashMap<>();

        for (String title : titles) {
            List<Movie> results = apiClient.searchMovies(title);

            if (results == null) {
                return null;
            }

            if (results.isEmpty()) {
                System.out.println("Nerasta filmu pagal: " + title);
            }

            for (Movie movie : results) {
                foundMovies.putIfAbsent(movie.getId(), movie);
            }
        }

        return new ArrayList<>(foundMovies.values());
    }

    private List<Movie> chooseMovies(List<Movie> foundMovies) {
        while (true) {
            String text = input.readText(
                    "\nPasirinkite filmu numerius (pvz. 1, 3) arba 0 ieskoti is naujo: "
            );

            if (text.equals("0")) {
                return null;
            }

            List<Movie> selectedMovies = MenuSelection.select(text, foundMovies);

            if (selectedMovies.isEmpty()) {
                System.out.println("Neteisingi filmu numeriai. Bandykite dar karta.");
                continue;
            }

            System.out.println("\n=== PASIRINKTI FILMAI ===");
            MovieDisplay.showTitles(selectedMovies);

            int confirmation = input.readInt("\n1. Patvirtinti, 2. Pasirinkti is naujo: ", 1, 2);

            if (confirmation == 1) {
                return selectedMovies;
            }
        }
    }
}
