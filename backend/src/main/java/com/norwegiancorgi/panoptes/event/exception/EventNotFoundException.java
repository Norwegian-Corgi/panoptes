package com.norwegiancorgi.panoptes.event.exception;

public class EventNotFoundException extends RuntimeException {
    public EventNotFoundException(String id) {
        super("Event not found: " + id);
    }
}
