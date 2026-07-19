package com.norwegiancorgi.panoptes.agent.exception;

public class AgentClassLoadException extends RuntimeException {
    public AgentClassLoadException(String agentName, String message) {
        super("Agent '" + agentName + "': " + message);
    }

    public AgentClassLoadException(String agentName, String message, Throwable cause) {
        super("Agent '" + agentName + "': " + message, cause);
    }
}
