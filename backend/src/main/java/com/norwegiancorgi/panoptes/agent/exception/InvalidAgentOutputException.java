package com.norwegiancorgi.panoptes.agent.exception;

import com.networknt.schema.ValidationMessage;

import java.util.Set;

public class InvalidAgentOutputException extends RuntimeException {
    public InvalidAgentOutputException(String agentName, String message) {
        super("Agent '" + agentName + "' produced invalid output: " + message);
    }

    public InvalidAgentOutputException(String agentName, Set<ValidationMessage> errors) {
        super("Agent '" + agentName + "' output does not satisfy outputSchema: " + errors);
    }
}
