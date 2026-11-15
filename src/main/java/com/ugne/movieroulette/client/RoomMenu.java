package com.ugne.movieroulette.client;

import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.room.RoomDtos;

import java.util.List;
import java.util.Locale;

public class RoomMenu {

    private final ConsoleInput input;
    private final MovieApiClient apiClient;
    private final PreferencesMenu preferencesMenu;

    public RoomMenu(ConsoleInput input, MovieApiClient apiClient, PreferencesMenu preferencesMenu) {
        this.input = input;
        this.apiClient = apiClient;
        this.preferencesMenu = preferencesMenu;
    }

    public void createRoom() {
        System.out.println("\n=== SUKURTI MOVIE ROOM ===");

        RoomDtos.JoinResponse response = apiClient.createRoom();

        if (response == null) {
            System.out.println("Nepavyko sukurti kambario.");
            return;
        }

        System.out.println("\nKambarys sekmingai sukurtas!");
        System.out.println("Kambario kodas: " + response.code());

        openRoom(response.code(), response.participantId());
    }

    public void joinRoom() {
        System.out.println("\n=== PRISIJUNGTI PRIE MOVIE ROOM ===");

        String roomCode = readRoomCode();
        RoomDtos.JoinResponse response = apiClient.joinRoom(roomCode);

        if (response == null) {
            System.out.println("Prisijungti nepavyko. Patikrinkite kambario koda.");
            return;
        }

        System.out.println("\nSekmingai prisijungta!");
        openRoom(response.code(), response.participantId());
    }

    private String readRoomCode() {
        while (true) {
            String code = input.readText("Iveskite 5 raidziu kambario koda: ")
                    .toUpperCase(Locale.ROOT);

            if (code.matches("[A-Z]{5}")) {
                return code;
            }

            System.out.println("Neteisingas kodas. Reikia 5 raidziu (A-Z).");
        }
    }

    private void openRoom(String roomCode, String participantId) {
        List<Movie> recommendations = null;

        while (true) {
            RoomDtos.RoomView room = apiClient.getRoom(roomCode);

            if (room == null) {
                System.out.println("Nepavyko gauti kambario duomenu.");
                return;
            }

            RoomDtos.ParticipantView me = findParticipant(room, participantId);

            if (me == null) {
                System.out.println("Jusu dalyvio kambaryje nerasta.");
                return;
            }

            boolean allSubmitted = allPreferencesSubmitted(room);

            if (allSubmitted && recommendations == null) {
                recommendations = apiClient.getRoomRecommendations(roomCode);

                if (recommendations != null) {
                    MovieDisplay.showRecommendations(recommendations);
                }
            }

            boolean canSpin = allSubmitted && recommendations != null && !recommendations.isEmpty();

            showParticipants(room, participantId);
            showActions(room, me, canSpin);

            int choice = input.readInt("Pasirinkimas: ", 0, canSpin ? 3 : 2);

            switch (choice) {
                case 1 -> {
                    continue;
                }
                case 2 -> handleParticipantAction(roomCode, participantId, room, me);
                case 3 -> MovieDisplay.showRandomMovie(apiClient.getRandomMovieGroup(roomCode));
                case 0 -> {
                    if (leaveRoom(roomCode, participantId)) {
                        return;
                    }
                }
            }
        }
    }

    private RoomDtos.ParticipantView findParticipant(RoomDtos.RoomView room, String participantId) {
        for (RoomDtos.ParticipantView participant : room.participants()) {
            if (participant.id().equals(participantId)) {
                return participant;
            }
        }

        return null;
    }

    private void showParticipants(RoomDtos.RoomView room, String participantId) {
        System.out.println("\n=== KAMBARYS " + room.code() + " ===");

        for (RoomDtos.ParticipantView participant : room.participants()) {
            String status = participant.ready() ? "Pasiruoses" : "Nepasiruoses";
            String creator = participant.creator() ? " (kurejas)" : "";
            String me = participant.id().equals(participantId) ? " [TU]" : "";
            String preferencesStatus = participant.preferencesSubmitted() ? " | Pageidavimai pateikti" : "";

            System.out.println(participant.displayName() + creator + me + " - " + status + preferencesStatus);
        }
    }

    private void showActions(RoomDtos.RoomView room, RoomDtos.ParticipantView me, boolean canSpin) {
        System.out.println("\n1. Atnaujinti dalyviu sarasa");

        if (!room.preferencesOpen()) {
            System.out.println("2. " + (me.ready()
                    ? "Pazymeti, kad nepasiruoses"
                    : "Pazymeti, kad pasiruoses"));
        } else if (!me.preferencesSubmitted()) {
            System.out.println("2. Pildyti filmo pageidavimus");
        } else {
            System.out.println("2. Perziureti pateikimo busena");
        }

        if (canSpin) {
            System.out.println("3. Sukti Movie Roulette");
        }

        System.out.println("0. Iseiti is kambario");
    }

    private void handleParticipantAction(String roomCode, String participantId,
                                         RoomDtos.RoomView room, RoomDtos.ParticipantView me) {
        if (!room.preferencesOpen()) {
            updateReady(roomCode, participantId, !me.ready());
        } else if (!me.preferencesSubmitted()) {
            submitPreferences(roomCode, participantId);
        } else {
            System.out.println("Jusu pageidavimai jau pateikti.");
        }
    }

    private void updateReady(String roomCode, String participantId, boolean ready) {
        RoomDtos.RoomView updated = apiClient.updateReady(roomCode, participantId, ready);

        if (updated != null && updated.preferencesOpen()) {
            System.out.println("Visi pasiruose! Galima pildyti pageidavimus.");
        }
    }

    private void submitPreferences(String roomCode, String participantId) {
        System.out.println("\n=== GRUPINES FILMU PAIESKOS PAGEIDAVIMAI ===");

        RoomDtos.PreferencesRequest preferences = preferencesMenu.readPreferences();
        RoomDtos.RoomView updated = apiClient.saveRoomPreferences(roomCode, participantId, preferences);

        if (updated == null) {
            return;
        }

        System.out.println("Pageidavimai sekmingai issaugoti!");

        if (!allPreferencesSubmitted(updated)) {
            waitForOthers(roomCode);
        }
    }

    private boolean allPreferencesSubmitted(RoomDtos.RoomView room) {
        return room.preferencesOpen()
                && room.participants().size() >= 2
                && room.participants().stream().allMatch(RoomDtos.ParticipantView::preferencesSubmitted);
    }

    private void waitForOthers(String roomCode) {
        System.out.println("\nLaukiama kitu dalyviu pageidavimu...");

        for (int i = 0; i < 30; i++) {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }

            RoomDtos.RoomView room = apiClient.getRoom(roomCode);

            if (room == null) {
                return;
            }

            if (allPreferencesSubmitted(room)) {
                System.out.println("\nVisi dalyviai pateike pageidavimus!");
                return;
            }

            if (room.participants().size() < 2) {
                System.out.println("Kambaryje nebeliko pakankamai dalyviu.");
                return;
            }
        }

        System.out.println("Dar laukiama kitu dalyviu.");
        System.out.println("Pasirinkite 1, kad vel patikrintumete kambari.");
    }

    private boolean leaveRoom(String roomCode, String participantId) {
        if (apiClient.leaveRoom(roomCode, participantId)) {
            System.out.println("Sekmingai isejote is kambario.");
            return true;
        }

        System.out.println("Nepavyko iseiti is kambario.");
        return false;
    }
}
