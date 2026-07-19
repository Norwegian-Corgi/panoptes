package com.norwegiancorgi.panoptes.sdk;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;

/**
 * Runtime metadata and platform utilities exposed to an {@link Agent} during
 * {@link Agent#execute(JsonNode, AgentContext) execute}. Provided by the platform;
 * agents never construct their own.
 */
public interface AgentContext {

    /** The registered name of the agent being invoked. */
    String getAgentName();

    /** The static parameters configured for the agent, from its registration JSON. */
    JsonNode getParameters();

    /** Logger scoped to this agent; entries are captured by the platform. */
    Logger getLogger();
}
