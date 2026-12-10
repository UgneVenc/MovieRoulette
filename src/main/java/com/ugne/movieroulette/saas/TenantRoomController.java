package com.ugne.movieroulette.saas;

import com.ugne.movieroulette.model.Movie;
import com.ugne.movieroulette.saas.TenantRoomDtos.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v2/rooms")
public class TenantRoomController {

    private final TenantRoomJdbcService rooms;
    private final TenantRecommendationsService recommendations;

    public TenantRoomController(
            TenantRoomJdbcService rooms,
            TenantRecommendationsService recommendations
    ) {
        this.rooms = rooms;
        this.recommendations = recommendations;
    }

    @PostMapping
    public JoinResponse create(
            @RequestParam(required = false) Long organizationId,
            Authentication auth
    ) {
        return rooms.create(auth, organizationId);
    }

    @PostMapping("/{code}/join")
    public JoinResponse join(
            @PathVariable String code,
            Authentication auth
    ) {
        return rooms.join(auth, code);
    }

    @GetMapping("/{code}")
    public RoomView state(
            @PathVariable String code,
            Authentication auth
    ) {
        return rooms.room(auth, code);
    }

    @PutMapping("/{code}/participants/{participantId}/ready")
    public RoomView ready(
            @PathVariable String code,
            @PathVariable String participantId,
            @RequestParam boolean ready,
            Authentication auth
    ) {
        return rooms.ready(auth, code, participantId, ready);
    }

    @DeleteMapping("/{code}/participants/{participantId}")
    public void leave(
            @PathVariable String code,
            @PathVariable String participantId,
            Authentication auth
    ) {
        rooms.leave(auth, code, participantId);
    }

    @PostMapping("/{code}/participants/{participantId}/preferences")
    public RoomView preferences(
            @PathVariable String code,
            @PathVariable String participantId,
            @Valid @RequestBody PreferencesRequest request,
            Authentication auth
    ) {
        return rooms.preferences(
                auth, code, participantId, request
        );
    }

    @GetMapping("/{code}/recommendations")
    public List<Movie> recommendations(
            @PathVariable String code,
            Authentication auth
    ) {
        return recommendations.forRoom(auth, code);
    }

    @GetMapping("/{code}/recommendations/explain")
    public TenantRecommendationsService.Explanation explain(
            @PathVariable String code,
            Authentication auth
    ) {
        return recommendations.explainRoom(auth, code);
    }

    // Bendra grupės ruletė.
    // Visi kambario dalyviai gauna tą patį filmą.
    @PostMapping("/{code}/recommendations/MovieRoulette")
    public Movie roulette(
            @PathVariable String code,
            Authentication auth
    ) {
        return recommendations.rouletteForRoom(auth, code);
    }
}