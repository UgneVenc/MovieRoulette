package com.ugne.movieroulette.saas;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** JSON laukų vardai suderinti su senuoju MovieApiClient / RoomDtos. */
public final class TenantRoomDtos {
    private TenantRoomDtos() {}

    public record JoinResponse(String code, String participantId) {}
    public record ParticipantView(String id, String displayName, boolean creator,
                                  boolean ready, boolean preferencesSubmitted) {}
    public record RoomView(String code, boolean preferencesOpen,
                           List<ParticipantView> participants) {}
    public record PreferencesRequest(
            @NotNull List<String> genres,
            String mood,
            @Min(1) @Max(600) int maxDuration,
            List<Long> similarMovieIds) {}
    public record ParticipantPreferences(List<String> genres, String mood,
                                         int maxDuration, List<Long> similarMovieIds) {}
}
