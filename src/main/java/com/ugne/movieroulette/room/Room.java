package com.ugne.movieroulette.room;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Room {

    private final String code;

    private final Map<String, Participant> participants =
            new LinkedHashMap<>();

    private int nextParticipantNumber = 1;
    private boolean preferencesOpen = false;

    public Room(String code) {
        this.code = code;
        addParticipantInternal(true);
    }

    public synchronized String getCreatorId() {
        return participants.values()
                .iterator()
                .next()
                .getId();
    }

    private Participant addParticipantInternal(boolean creator) {

        Participant participant = new Participant(
                nextParticipantNumber++,
                creator
        );

        participants.put(participant.getId(), participant);

        return participant;
    }

    public synchronized Participant join() {

        if (preferencesOpen) {
            throw new IllegalStateException(
                    "Kambaryje jau prasidejo pageidavimu etapas"
            );
        }

        return addParticipantInternal(false);
    }

    public synchronized boolean setReady(
            String participantId,
            boolean ready
    ) {

        if (preferencesOpen) {
            return false;
        }

        Participant participant = participants.get(participantId);

        if (participant == null) {
            return false;
        }

        participant.setReady(ready);

        // Grupinei paieskai reikia bent dvieju dalyviu.
        if (participants.size() >= 2 &&
                participants.values().stream()
                        .allMatch(Participant::isReady)) {

            preferencesOpen = true;
        }

        return true;
    }

    public synchronized boolean leave(String participantId) {

        Participant leaving = participants.remove(participantId);

        if (leaving == null) {
            return false;
        }

        // Jei isejo kurejas, parenkame nauja.
        if (leaving.isCreator() && !participants.isEmpty()) {
            participants.values()
                    .iterator()
                    .next()
                    .setCreator(true);
        }

        return true;
    }

    public synchronized boolean isEmpty() {
        return participants.isEmpty();
    }

    public synchronized boolean savePreferences(
            String participantId,
            RoomDtos.PreferencesRequest preferences
    ) {

        if (!preferencesOpen) {
            return false;
        }

        Participant participant = participants.get(participantId);

        if (participant == null ||
                participant.hasSubmittedPreferences()) {
            return false;
        }

        participant.setPreferences(preferences);
        return true;
    }

    public synchronized RoomDtos.RoomView snapshot() {

        var views = new ArrayList<RoomDtos.ParticipantView>();

        for (Participant participant : participants.values()) {

            views.add(new RoomDtos.ParticipantView(
                    participant.getId(),
                    participant.getDisplayName(),
                    participant.isCreator(),
                    participant.isReady(),
                    participant.hasSubmittedPreferences()
            ));
        }

        return new RoomDtos.RoomView(
                code,
                preferencesOpen,
                views
        );
    }

    public synchronized List<RoomDtos.PreferencesRequest> getAllPreferences() {
        return participants.values().stream().map(Participant::getPreferences).toList();
    }

    public synchronized boolean allPreferencesSubmitted() {

        return preferencesOpen
                && participants.size() >= 2
                && participants.values().stream()
                .allMatch(Participant::hasSubmittedPreferences);
    }

}
