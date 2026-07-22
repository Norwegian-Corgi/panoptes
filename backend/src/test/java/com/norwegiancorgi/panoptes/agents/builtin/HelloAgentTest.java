package com.norwegiancorgi.panoptes.agents.builtin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

class HelloAgentTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void execute_greetsByNameUsingGreetingFromParameters() throws Exception {
        JsonNode input = mapper.readTree("{\"name\":\"panoptes\"}");

        JsonNode output = new HelloAgent().execute(input, context("{\"greeting\":\"Hi\"}"));

        assertThat(output.path("message").asText()).isEqualTo("Hi, panoptes");
    }

    @Test
    void execute_fallsBackToDefaultGreeting_whenParametersAreEmpty() throws Exception {
        JsonNode output = new HelloAgent().execute(
                mapper.createObjectNode(), context("{}"));

        assertThat(output.path("message").asText()).isEqualTo("Hello, world");
    }

    @Test
    void execute_fallsBackToDefaultName_whenInputNameIsMissing() throws Exception {
        JsonNode output = new HelloAgent().execute(
                mapper.createObjectNode(), context("{\"greeting\":\"Hey\"}"));

        assertThat(output.path("message").asText()).isEqualTo("Hey, world");
    }

    @Test
    void execute_outputHasMessageField() throws Exception {
        JsonNode input = mapper.readTree("{\"name\":\"test\"}");

        JsonNode output = new HelloAgent().execute(input, context("{}"));

        assertThat(output.has("message")).isTrue();
        assertThat(output.path("message").isTextual()).isTrue();
    }

    private AgentContext context(String paramsJson) throws Exception {
        JsonNode params = mapper.readTree(paramsJson);
        return new AgentContext() {
            @Override public String getAgentName() { return "hello"; }
            @Override public JsonNode getParameters() { return params; }
            @Override public Logger getLogger() { return LoggerFactory.getLogger("agent.hello"); }
        };
    }
}
