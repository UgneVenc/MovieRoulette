package com.ugne.movieroulette.client;

public class ConsoleMenu {

    private final ConsoleInput input;
    private final MovieApiClient apiClient;
    private final MovieCatalogMenu catalogMenu;
    private final IndividualSearchMenu individualSearchMenu;
    private final RoomMenu roomMenu;

    public ConsoleMenu(ConsoleInput input, MovieApiClient apiClient) {
        this.input = input;
        this.apiClient = apiClient;

        PreferencesMenu preferencesMenu = new PreferencesMenu(input, apiClient);

        this.catalogMenu = new MovieCatalogMenu(input, apiClient);
        this.individualSearchMenu = new IndividualSearchMenu(input, apiClient, preferencesMenu);
        this.roomMenu = new RoomMenu(input, apiClient, preferencesMenu);
    }

    public void start() {
        if (!apiClient.isServerRunning()) {
            System.out.println("Nepavyko prisijungti prie serverio!");
            return;
        }

        System.out.println("Prisijungta prie MovieRoulette serverio!");

        while (true) {
            showMainMenu();

            int choice = input.readInt("Pasirinkimas: ", 0, 4);

            switch (choice) {
                case 1 -> catalogMenu.show();
                case 2 -> individualSearchMenu.start();
                case 3 -> roomMenu.createRoom();
                case 4 -> roomMenu.joinRoom();
                case 0 -> {
                    System.out.println("Iki pasimatymo!");
                    return;
                }
            }
        }
    }

    private void showMainMenu() {
        System.out.println("\n========== MOVIE ROULETTE ==========");
        System.out.println("1. Perziureti filmu kataloga");
        System.out.println("2. Individuali filmo paieska");
        System.out.println("3. Sukurti Movie Room");
        System.out.println("4. Prisijungti prie Movie Room");
        System.out.println("0. Iseiti");
        System.out.println("====================================");
    }
}
