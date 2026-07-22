package com.norwegiancorgi.panoptes.agents.builtin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConditionalForwardAgentTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void execute_returnsInput_whenConditionIsTrue() throws Exception {
        JsonNode input = mapper.readTree("{\"status\":\"active\"}");

        JsonNode output = new ConditionalForwardAgent().execute(
                input, context("#input['status'] == 'active'"));

        assertThat(output).isEqualTo(input);
    }

    @Test
    void execute_returnsForwardedFalse_whenConditionIsFalse() throws Exception {
        JsonNode input = mapper.readTree("{\"count\":3}");

        JsonNode output = new ConditionalForwardAgent().execute(
                input, context("#input['count'] > 5"));

        assertThat(output.path("forwarded").asBoolean()).isFalse();
        assertThat(output.size()).isEqualTo(1);
    }

    @Test
    void execute_evaluatesNumericComparison() throws Exception {
        JsonNode input = mapper.readTree("{\"score\":100}");

        JsonNode output = new ConditionalForwardAgent().execute(
                input, context("#input['score'] >= 90"));

        assertThat(output).isEqualTo(input);
    }

    @Test
    void execute_throwsIllegalArgument_whenConditionIsBlank() {
        assertThatThrownBy(() -> new ConditionalForwardAgent().execute(
                mapper.createObjectNode(), context("")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("condition must not be blank");
    }

    @Test
    void execute_throwsIllegalArgument_whenConditionIsWhitespace() {
        assertThatThrownBy(() -> new ConditionalForwardAgent().execute(
                mapper.createObjectNode(), context("   ")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("condition must not be blank");
    }

    @Test
    void execute_throwsIllegalArgument_forInvalidSpelSyntax() {
        assertThatThrownBy(() -> new ConditionalForwardAgent().execute(
                mapper.createObjectNode(), context("&&& invalid")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid condition expression");
    }

    @Test
    void execute_throwsIllegalArgument_whenEvaluationFails() {
        // T() type expressions are blocked by SimpleEvaluationContext
        assertThatThrownBy(() -> new ConditionalForwardAgent().execute(
                mapper.createObjectNode(),
                context("T(java.lang.System).currentTimeMillis() > 0")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Condition evaluation failed");
    }

    private AgentContext context(String condition) {
        ObjectNode params = JsonNodeFactory.instance.objectNode();
        params.put("condition", condition);
        return new AgentContext() {
            @Override public String getAgentName() { return "conditional-forward"; }
            @Override public JsonNode getParameters() { return params; }
            @Override public Logger getLogger() { return LoggerFactory.getLogger("agent.cf"); }
        };
    }
}
