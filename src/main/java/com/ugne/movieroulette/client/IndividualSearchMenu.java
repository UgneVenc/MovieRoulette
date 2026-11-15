package com.ugne.movieroulette.client;

import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.room.RoomDtos;

import java.util.List;

public class IndividualSearchMenu {

    private final ConsoleInput input;
    private final MovieApiClient apiClient;
    private final PreferencesMenu preferencesMenu;

    public IndividualSearchMenu(ConsoleInput input, MovieApiClient apiClient, PreferencesMenu preferencesMenu) {
        this.input = input;
        this.apiClient = apiClient;
        this.preferencesMenu = preferencesMenu;
    }

    public void start() {
        System.out.println("\n=== INDIVIDUALI FILMO PAIESKA ===");

        RoomDtos.PreferencesRequest preferences = preferencesMenu.readPreferences();

        System.out.println("\nPageidavimai sekmingai ivesti!");

        List<Movie> recommendations = apiClient.getIndividualRecommendations(preferences);

        if (recommendations == null) {
            System.out.println("Nepavyko gauti rekomendaciju.");
            return;
        }

        MovieDisplay.showRecommendations(recommendations);

        if (!recommendations.isEmpty()) {
            offerRoulette(preferences);
        }
    }

    private void offerRoulette(RoomDtos.PreferencesRequest preferences) {
        System.out.println("\n1. Sukti Movie Roulette");
        System.out.println("0. Grizti i pagrindini meniu");

        int choice = input.readInt("Pasirinkimas: ", 0, 1);

        if (choice == 1) {
            MovieDisplay.showRandomMovie(apiClient.getRandomMovieIndividual(preferences));
        }
    }
}
