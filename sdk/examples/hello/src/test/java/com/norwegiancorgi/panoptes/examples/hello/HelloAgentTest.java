package com.norwegiancorgi.panoptes.examples.hello;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

class HelloAgentTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void greetsByNameUsingGreetingFromParameters() throws Exception {
        HelloAgent agent = new HelloAgent();
        JsonNode input = mapper.readTree("{\"name\":\"panoptes\"}");
        AgentContext context = stubContext(mapper.readTree("{\"greeting\":\"hi\"}"));

        JsonNode output = agent.execute(input, context);

        assertThat(output.path("message").asText()).isEqualTo("hi, panoptes");
    }

    @Test
    void fallsBackToDefaultsWhenInputAndParamsAreEmpty() throws Exception {
        HelloAgent agent = new HelloAgent();
        JsonNode output = agent.execute(mapper.createObjectNode(), stubContext(mapper.createObjectNode()));

        assertThat(output.path("message").asText()).isEqualTo("hello, world");
    }

    private AgentContext stubContext(JsonNode parameters) {
        return new AgentContext() {
            @Override
            public String getAgentName() {
                return "hello-agent";
            }

            @Override
            public JsonNode getParameters() {
                return parameters;
            }

            @Override
            public Logger getLogger() {
                return LoggerFactory.getLogger("agent.hello-agent");
            }
        };
    }
}
