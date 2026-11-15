package com.ugne.movieroulette.room;

import java.util.UUID;

public class Participant {

    private final String id;
    private final String displayName;
    private boolean creator;
    private boolean ready;
    private RoomDtos.PreferencesRequest preferences;

    public Participant(int number, boolean creator) {
        this.id = UUID.randomUUID().toString();
        this.displayName = "Dalyvis " + number;
        this.creator = creator;
        this.ready = false;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isCreator() {
        return creator;
    }

    public void setCreator(boolean creator) {
        this.creator = creator;
    }

    public boolean isReady() {
        return ready;
    }

    public void setReady(boolean ready) {
        this.ready = ready;
    }

    public boolean hasSubmittedPreferences() {
        return preferences != null;
    }

    public RoomDtos.PreferencesRequest getPreferences() {
        return preferences;
    }

    public void setPreferences(RoomDtos.PreferencesRequest preferences) {
        this.preferences = preferences;
    }
}
