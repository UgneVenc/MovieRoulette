package com.ugne.movieroulette.client;

import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.room.RoomDtos;

import java.util.List;

public class PreferencesMenu {

    private final ConsoleInput input;
    private final SimilarMoviesMenu similarMoviesMenu;

    private static final List<String> GENRES = List.of(
            "Veiksmo", "Komedija", "Drama", "Siaubo", "Fantastika",
            "Mokslinė fantastika", "Trileris", "Romantinis", "Nuotykių",
            "Animacija", "Kriminalinis", "Detektyvinis", "Dokumentinis",
            "Istorinis", "Miuziklas", "Šeimos"
    );

    private static final List<String> MOODS = List.of(
            "Linksma", "Įtempta", "Rami", "Liūdna", "Romantiška"
    );

    public PreferencesMenu(ConsoleInput input, MovieApiClient apiClient) {
        this.input = input;
        this.similarMoviesMenu = new SimilarMoviesMenu(input, apiClient);
    }

    public RoomDtos.PreferencesRequest readPreferences() {
        List<String> genres = selectGenres();
        List<Movie> selectedMovies = similarMoviesMenu.selectMovies();
        String mood = selectMood();
        int maxDuration = input.readInt("Maksimali filmo trukme (min): ", 1, 600);

        SearchCriteria criteria = new SearchCriteria(genres, mood, maxDuration, selectedMovies);

        showPreferences(criteria, selectedMovies);

        List<Long> movieIds = selectedMovies.stream()
                .map(Movie::getId)
                .toList();

        return new RoomDtos.PreferencesRequest(
                criteria.genres(), criteria.mood(), criteria.maxDuration(), movieIds
        );
    }

    private List<String> selectGenres() {
        System.out.println("\nPasirinkite megstamus zanrus:");
        showOptions(GENRES);

        while (true) {
            String text = input.readText("Iveskite zanru numerius (pvz. 1, 2, 5): ");

            List<String> selected = MenuSelection.select(text, GENRES);

            if (!selected.isEmpty()) {
                return selected;
            }

            System.out.println("Neteisingi zanrai. Bandykite dar karta.");
        }
    }

    private String selectMood() {
        System.out.println("\nPasirinkite nuotaika:");
        showOptions(MOODS);

        int choice = input.readInt("Pasirinkimas: ", 1, MOODS.size());
        return MOODS.get(choice - 1);
    }

    private void showOptions(List<String> options) {
        for (int i = 0; i < options.size(); i++) {
            System.out.println((i + 1) + ". " + options.get(i));
        }
    }

    private void showPreferences(SearchCriteria criteria, List<Movie> selectedMovies) {
        System.out.println("\n=== JUSU PAGEIDAVIMAI ===");
        System.out.println("Zanrai: " + String.join(", ", criteria.genres()));
        System.out.println("Nuotaika: " + criteria.mood());
        System.out.println("Maksimali trukme: " + criteria.maxDuration() + " min");
        System.out.println("Patike filmai:");
        MovieDisplay.showTitles(selectedMovies);
    }
}
