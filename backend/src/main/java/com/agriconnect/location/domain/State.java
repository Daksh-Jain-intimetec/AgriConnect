package com.agriconnect.location.domain;

public record State(Long id, String name, boolean active) {

    public static State create(String name) {
        return new State(null, Places.cleanName(name, "name", "State name", Places.STATE_MAX), true);
    }

    public State renamed(String newName) {
        return new State(id, Places.cleanName(newName, "name", "State name", Places.STATE_MAX), active);
    }

    public State withActive(boolean value) {
        return new State(id, name, value);
    }
}
