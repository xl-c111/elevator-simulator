package com.fdmgroup.elevator.messaging;

/**
 * Immutable event envelope used by the in-memory message bus.
 */
public final class Event {
    private final int id;
    private final char type;
    private final String message;
    private final Object object;

    /**
     * Creates a string-backed event.
     *
     * @param id event owner id
     * @param type event type code
     * @param message string payload
     */
    public Event(int id, char type, String message) {
        this.id = id;
        this.type = type;
        this.message = message;
        this.object = null;
    }

    /**
     * Creates an object-backed event.
     *
     * @param id event owner id
     * @param type event type code
     * @param object object payload
     */
    public Event(int id, char type, Object object) {
        this.id = id;
        this.type = type;
        this.message = null;
        this.object = object;
    }

    /**
     * Gets the event owner id.
     *
     * @return event id
     */
    public int getId() {
        return id;
    }

    /**
     * Gets the event type code.
     *
     * @return event type code
     */
    public char getType() {
        return type;
    }

    /**
     * Gets the string payload.
     *
     * @return message payload
     */
    public String getMessage() {
        return message;
    }

    /**
     * Gets the object payload.
     *
     * @return object payload
     */
    public Object getObject() {
        return object;
    }

    /**
     * Checks whether the event matches the given id and type.
     *
     * @param id event owner id
     * @param type event type code
     * @return true when the event matches
     */
    public boolean matches(int id, char type) {
        return this.id == id && this.type == type;
    }
}
