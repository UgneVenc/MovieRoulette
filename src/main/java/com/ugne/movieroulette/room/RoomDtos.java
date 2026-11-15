package com.ugne.movieroulette.room;

import java.util.List;

public class RoomDtos {

    private RoomDtos() {
    }

    public record JoinResponse(
            String code,
            String participantId
    ) {
    }

    public record ParticipantView(
            String id,
            String displayName,
            boolean creator,
            boolean ready,
            boolean preferencesSubmitted
    ) {
    }

    public record RoomView(
            String code,
            boolean preferencesOpen,
            List<ParticipantView> participants
    ) {
    }

    public record PreferencesRequest(
            List<String> genres,
            String mood,
            int maxDuration,
            List<Long> similarMovieIds
    ) {
        public PreferencesRequest {
            genres = List.copyOf(genres);
            similarMovieIds = List.copyOf(similarMovieIds);
        }
    }
}
