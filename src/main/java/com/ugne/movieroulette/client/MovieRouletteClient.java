package com.ugne.movieroulette.client;

public class MovieRouletteClient {

    public static void main(String[] args) {

        MovieApiClient apiClient = new MovieApiClient();
        ConsoleInput input = new ConsoleInput();

        ConsoleMenu menu = new ConsoleMenu(input, apiClient);

        menu.start();
    }
}
