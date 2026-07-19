package com.norwegiancorgi.panoptes.agent.exception;

public class AgentAlreadyExistsException extends RuntimeException {
    public AgentAlreadyExistsException(String name) {
        super("Agent with name already exists: " + name);
    }
}
