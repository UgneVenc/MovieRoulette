package com.ugne.movieroulette.room;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RoomService {

    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 5;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();

    public RoomDtos.JoinResponse createRoom() {

        while (true) {

            String code = generateCode();
            Room room = new Room(code);

            if (rooms.putIfAbsent(code, room) == null) {

                return new RoomDtos.JoinResponse(
                        code,
                        room.getCreatorId()
                );
            }
        }
    }

    public synchronized RoomDtos.JoinResponse joinRoom(String code) {

        Room room = getExistingRoom(code);
        Participant participant;

        try {
            participant = room.join();
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    e.getMessage()
            );
        }

        return new RoomDtos.JoinResponse(
                code,
                participant.getId()
        );
    }

    public RoomDtos.RoomView getRoom(String code) {
        return getExistingRoom(code).snapshot();
    }

    public RoomDtos.RoomView updateReady(
            String code,
            String participantId,
            boolean ready
    ) {

        Room room = getExistingRoom(code);

        if (!room.setReady(participantId, ready)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Negalima pakeisti pasirengimo busenos"
            );
        }

        return room.snapshot();
    }

    public synchronized void leaveRoom(
            String code,
            String participantId
    ) {

        Room room = getExistingRoom(code);

        if (!room.leave(participantId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Dalyvis nerastas"
            );
        }

        if (room.isEmpty()) {
            rooms.remove(code, room);
        }
    }

    public RoomDtos.RoomView savePreferences(
            String code,
            String participantId,
            RoomDtos.PreferencesRequest preferences
    ) {

        if (preferences == null ||
                preferences.genres() == null ||
                preferences.genres().isEmpty() ||
                preferences.mood() == null ||
                preferences.mood().isBlank() ||
                preferences.maxDuration() < 1 ||
                preferences.maxDuration() > 600 ||
                preferences.similarMovieIds() == null ||
                preferences.similarMovieIds().stream()
                        .anyMatch(id -> id == null || id <= 0)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Neteisingi filmo kriterijai"
            );
        }

        Room room = getExistingRoom(code);

        if (!room.savePreferences(participantId, preferences)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Pageidavimu pateikti negalima"
            );
        }

        return room.snapshot();
    }

    private Room getExistingRoom(String code) {

        if (code == null || !code.matches("[A-Z]{5}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Neteisingas kambario kodas"
            );
        }

        Room room = rooms.get(code);

        if (room == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Kambarys nerastas"
            );
        }

        return room;
    }

    private String generateCode() {

        StringBuilder code = new StringBuilder();

        for (int i = 0; i < CODE_LENGTH; i++) {

            int index = random.nextInt(LETTERS.length());
            code.append(LETTERS.charAt(index));
        }

        return code.toString();
    }

    public List<RoomDtos.PreferencesRequest> getAllPreferences(String roomCode) {
        Room room = getExistingRoom(roomCode);
        return room.getAllPreferences();
    }


    public boolean allPreferencesSubmitted(String roomCode) {
        Room room = getExistingRoom(roomCode);
        return room.allPreferencesSubmitted();
    }

}
