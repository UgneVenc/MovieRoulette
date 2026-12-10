package com.ugne.movieroulette.recommendation;

import com.ugne.movieroulette.client.MovieApiClient;
import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.room.RoomDtos;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class RecommendationPerformanceTest {

    private final List<MovieApiClient> clients =
            new ArrayList<>();

    private final List<RoomDtos.JoinResponse> participants =
            new ArrayList<>();

    private String roomCode;

    // Sukuriamas kambarys su nurodytu skirtingų naudotojų skaičiumi.
    private void prepareRoom(int participantCount) {

        String password = System.getenv("MOVIE_DEMO_PASSWORD");

        assertNotNull(
                password,
                "Nustatyk MOVIE_DEMO_PASSWORD"
        );

        for (int i = 1; i <= participantCount; i++) {

            String username =
                    "orgA_perf" + String.format("%02d", i);

            MovieApiClient client =
                    new MovieApiClient(username, password);

            assertTrue(
                    client.authenticate(),
                    "Nepavyko prisijungti: " + username
            );

            clients.add(client);
        }

        // Pirmasis naudotojas sukuria kambarį.
        RoomDtos.JoinResponse creator =
                clients.get(0).createRoom();

        assertNotNull(creator);

        roomCode = creator.code();

        participants.add(creator);

        // Prisijungia likę naudotojai.
        for (int i = 1; i < participantCount; i++) {

            RoomDtos.JoinResponse participant =
                    clients.get(i).joinRoom(roomCode);

            assertNotNull(participant);

            participants.add(participant);
        }

        // Patikrinama, ar visi dalyviai skirtingi.
        assertEquals(
                participantCount,
                participants.size()
        );

        assertEquals(
                (long) participantCount,
                participants.stream()
                        .map(RoomDtos.JoinResponse::participantId)
                        .distinct()
                        .count()
        );

        RoomDtos.RoomView room =
                clients.get(0).getRoom(roomCode);

        assertNotNull(room);

        assertEquals(
                participantCount,
                room.participants().size()
        );

        // Visi naudotojai pažymi pasiruošimą.
        for (int i = 0; i < participantCount; i++) {

            assertNotNull(
                    clients.get(i).updateReady(
                            roomCode,
                            participants.get(i).participantId(),
                            true
                    )
            );
        }

        // Sukuriami filmų pageidavimai.
        RoomDtos.PreferencesRequest preferences =
                new RoomDtos.PreferencesRequest(
                        List.of("Komedija", "Veiksmo"),
                        "Linksma",
                        180,
                        List.of()
                );

        // Kiekvienas pateikia savo pageidavimus.
        for (int i = 0; i < participantCount; i++) {

            assertNotNull(
                    clients.get(i).saveRoomPreferences(
                            roomCode,
                            participants.get(i).participantId(),
                            preferences
                    )
            );
        }
    }

    // ========================================
    // 1. GREITAVEIKOS TESTAS
    // ========================================

    @Test
    public void testRecommendationPerformance() {

        prepareRoom(10);

        MovieApiClient client = clients.get(0);

        // Apšilimo užklausa, neįtraukiama į matavimus.
        List<Movie> warmup =
                client.getRoomRecommendations(roomCode);

        assertNotNull(warmup);
        assertEquals(3, warmup.size());

        List<Double> times = new ArrayList<>();

        int successfulRequests = 0;

        for (int i = 0; i < 100; i++) {

            long start = System.nanoTime();

            List<Movie> movies =
                    client.getRoomRecommendations(roomCode);

            double duration =
                    (System.nanoTime() - start)
                            / 1_000_000.0;

            assertNotNull(movies);
            assertEquals(3, movies.size());

            times.add(duration);

            if (duration <= 1000) {
                successfulRequests++;
            }

            System.out.printf(
                    "Užklausa %d: %.2f ms%n",
                    i + 1,
                    duration
            );
        }

        times.sort(Double::compareTo);

        double p95 = times.get(94);

        System.out.println(
                "Laiku įvykdyta: " +
                        successfulRequests + "/100"
        );

        System.out.printf(
                "95-asis procentilis: %.2f ms%n",
                p95
        );

        assertTrue(
                successfulRequests >= 95,
                "Greitaveikos kriterijus nepasiektas"
        );
    }

    // ========================================
    // 2. BENDROS GRUPĖS RULETĖS TESTAS
    // ========================================

    @Test
    public void testSharedGroupRoulette() {

        prepareRoom(2);

        MovieApiClient firstUser = clients.get(0);
        MovieApiClient secondUser = clients.get(1);

        List<Movie> topThree =
                firstUser.getRoomRecommendations(roomCode);

        assertNotNull(topThree);
        assertEquals(3, topThree.size());

        Movie selected =
                firstUser.getRandomMovieGroup(roomCode);

        assertNotNull(selected);
        assertNotNull(selected.getId());

        Long selectedId = selected.getId();

        // Išrinktas filmas privalo priklausyti TOP 3.
        assertTrue(
                topThree.stream()
                        .anyMatch(movie ->
                                selectedId.equals(movie.getId()))
        );

        // Abu naudotojai ruletę spaudžia po 5 kartus.
        for (int i = 0; i < 5; i++) {

            Movie firstResult =
                    firstUser.getRandomMovieGroup(roomCode);

            Movie secondResult =
                    secondUser.getRandomMovieGroup(roomCode);

            assertNotNull(firstResult);
            assertNotNull(secondResult);

            assertEquals(
                    selectedId,
                    firstResult.getId(),
                    "Pirmam dalyviui filmas pasikeitė"
            );

            assertEquals(
                    selectedId,
                    secondResult.getId(),
                    "Antras dalyvis gavo kitą filmą"
            );
        }

        System.out.println(
                "Abiem naudotojams išrinktas tas pats filmas: "
                        + selected.getTitle()
        );

        System.out.println(
                "Bendros grupės ruletės testas sėkmingas"
        );
    }

    // ========================================
    // TESTINIŲ DUOMENŲ PAŠALINIMAS
    // ========================================

    @AfterEach
    public void cleanup() {

        if (roomCode == null) {
            return;
        }

        for (int i = participants.size() - 1;
             i >= 0; i--) {

            boolean removed = clients.get(i).leaveRoom(
                    roomCode,
                    participants.get(i).participantId()
            );

            if (!removed) {
                System.out.println(
                        "Nepavyko pašalinti testinio dalyvio"
                );
            }
        }
    }
}