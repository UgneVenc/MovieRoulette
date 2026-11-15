package com.ugne.movieroulette.controller;

import com.ugne.movieroulette.room.RoomDtos;
import com.ugne.movieroulette.room.RoomService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping
    public RoomDtos.JoinResponse createRoom() {
        return roomService.createRoom();
    }

    @PostMapping("/{code}/join")
    public RoomDtos.JoinResponse joinRoom(
            @PathVariable String code
    ) {
        return roomService.joinRoom(code);
    }

    @GetMapping("/{code}")
    public RoomDtos.RoomView getRoom(
            @PathVariable String code
    ) {
        return roomService.getRoom(code);
    }

    @PutMapping("/{code}/participants/{participantId}/ready")
    public RoomDtos.RoomView updateReady(
            @PathVariable String code,
            @PathVariable String participantId,
            @RequestParam boolean ready
    ) {
        return roomService.updateReady(
                code,
                participantId,
                ready
        );
    }

    @DeleteMapping("/{code}/participants/{participantId}")
    public void leaveRoom(
            @PathVariable String code,
            @PathVariable String participantId
    ) {
        roomService.leaveRoom(code, participantId);
    }

    @PostMapping("/{code}/participants/{participantId}/preferences")
    public RoomDtos.RoomView savePreferences(
            @PathVariable String code,
            @PathVariable String participantId,
            @RequestBody RoomDtos.PreferencesRequest preferences
    ) {
        return roomService.savePreferences(
                code,
                participantId,
                preferences
        );
    }
}
