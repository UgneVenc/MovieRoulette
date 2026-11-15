package com.ugne.movieroulette.client;

public class MovieCatalogMenu {

    private final ConsoleInput input;
    private final MovieApiClient apiClient;

    public MovieCatalogMenu(ConsoleInput input, MovieApiClient apiClient) {
        this.input = input;
        this.apiClient = apiClient;
    }

    public void show() {
        int page = 1;

        while (true) {
            MovieApiClient.MoviePage moviePage = apiClient.getMovies(page);

            if (moviePage == null) {
                return;
            }

            System.out.println(moviePage.content());
            System.out.println("1. Kitas puslapis");
            System.out.println("2. Ankstesnis puslapis");
            System.out.println("0. Grizti i pagrindini meniu");

            int choice = input.readInt("Pasirinkimas: ", 0, 2);

            switch (choice) {
                case 1 -> {
                    if (page < moviePage.totalPages()) {
                        page++;
                    } else {
                        System.out.println("Tai paskutinis puslapis.");
                    }
                }
                case 2 -> {
                    if (page > 1) {
                        page--;
                    } else {
                        System.out.println("Tai pirmas puslapis.");
                    }
                }
                case 0 -> {
                    return;
                }
            }
        }
    }
}
