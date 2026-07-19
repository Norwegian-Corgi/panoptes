package com.norwegiancorgi.panoptes.agent.exception;

public class AgentExecutionException extends RuntimeException {
    public AgentExecutionException(String agentName, Throwable cause) {
        super("Agent '" + agentName + "' threw during execution: " + cause.getMessage(), cause);
    }
}
