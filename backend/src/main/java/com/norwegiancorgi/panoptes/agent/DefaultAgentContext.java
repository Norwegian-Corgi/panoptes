package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class DefaultAgentContext implements AgentContext {

    private final String agentName;
    private final JsonNode parameters;
    private final Logger logger;

    DefaultAgentContext(AgentConfig config) {
        this.agentName = config.getName();
        this.parameters = config.getParameters() != null
                ? config.getParameters()
                : JsonNodeFactory.instance.objectNode();
        this.logger = LoggerFactory.getLogger("agent." + config.getName());
    }

    @Override
    public String getAgentName() {
        return agentName;
    }

    @Override
    public JsonNode getParameters() {
        return parameters;
    }

    @Override
    public Logger getLogger() {
        return logger;
    }
}
