package com.ugne.movieroulette.recommendation;

import com.ugne.movieroulette.client.MovieApiClient;
import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.room.RoomDtos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class RecommendationPerformanceTest {

    @Test
    public void testRecommendationPerformance() {

        MovieApiClient apiClient = new MovieApiClient();

        assertTrue(apiClient.isServerRunning());

        List<RoomDtos.JoinResponse> participants = new ArrayList<>();

        RoomDtos.JoinResponse creator = apiClient.createRoom();

        assertNotNull(creator);

        String roomCode = creator.code();
        participants.add(creator);

        try {

            for (int i = 0; i < 9; i++) {

                RoomDtos.JoinResponse participant =
                        apiClient.joinRoom(roomCode);

                assertNotNull(participant);
                participants.add(participant);
            }

            assertEquals(10, participants.size());

            for (RoomDtos.JoinResponse participant : participants) {

                assertNotNull(apiClient.updateReady(
                        roomCode,
                        participant.participantId(),
                        true
                ));
            }

            RoomDtos.PreferencesRequest preferences =
                    new RoomDtos.PreferencesRequest(
                            List.of("Komedija"),
                            "Linksma",
                            120,
                            List.of()
                    );

            for (RoomDtos.JoinResponse participant : participants) {

                assertNotNull(apiClient.saveRoomPreferences(
                        roomCode,
                        participant.participantId(),
                        preferences
                ));
            }

            int successfulRequests = 0;

            for (int i = 0; i < 100; i++) {

                long startTime = System.nanoTime();

                List<Movie> movies =
                        apiClient.getRoomRecommendations(roomCode);

                long endTime = System.nanoTime();

                double duration =
                        (endTime - startTime) / 1_000_000.0;

                assertNotNull(movies);
                assertEquals(3, movies.size());

                if (duration <= 1000) {
                    successfulRequests++;
                }

                System.out.println(
                        "Uzklausa " + (i + 1) + ": "
                                + duration + " ms"
                );
            }

            System.out.println(
                    "Laiku ivykdytos uzklausos: "
                            + successfulRequests + "/100"
            );

            assertTrue(successfulRequests >= 95);

        } finally {

            for (int i = participants.size() - 1; i >= 0; i--) {

                apiClient.leaveRoom(
                        roomCode,
                        participants.get(i).participantId()
                );
            }
        }
    }
}