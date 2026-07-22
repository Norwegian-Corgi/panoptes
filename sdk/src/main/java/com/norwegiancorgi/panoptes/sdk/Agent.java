package com.norwegiancorgi.panoptes.sdk;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Contract every Panoptes agent implements. The platform loads the implementing
 * class, calls {@link #execute(JsonNode, AgentContext)} once per invocation, and
 * publishes the returned JSON as an event.
 */
public interface Agent {

    /**
     * Runs the agent's logic. The input has already been validated against the
     * agent's declared input schema; a non-null returned value will be validated
     * against the declared output schema before being published.
     *
     * @param input   the event payload that triggered this invocation
     * @param context runtime metadata and platform utilities
     * @return the event payload to publish (must satisfy the agent's output schema),
     *         or {@code null} to signal that no event should be published — the
     *         invocation is recorded with a SKIPPED status and downstream
     *         subscribers are not notified
     * @throws Exception on any failure; the platform records it and does not
     *                   publish an output event
     */
    JsonNode execute(JsonNode input, AgentContext context) throws Exception;
}
