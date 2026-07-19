package com.norwegiancorgi.panoptes.agent.exception;

import com.networknt.schema.ValidationMessage;

import java.util.Set;

public class InvalidAgentInputException extends RuntimeException {
    public InvalidAgentInputException(String agentName, Set<ValidationMessage> errors) {
        super("Agent '" + agentName + "' input does not satisfy inputSchema: " + errors);
    }
}
