package com.norwegiancorgi.panoptes.sdk;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;

public interface AgentContext {
    String getAgentName();

    JsonNode getParameters();

    Logger getLogger();
}
