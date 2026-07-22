package com.norwegiancorgi.panoptes.agents.builtin;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.agents.AgentTypeDefinition;
import com.norwegiancorgi.panoptes.agents.AgentTypeProvider;
import com.norwegiancorgi.panoptes.agents.AgentTypeRegistry;
import com.norwegiancorgi.panoptes.sdk.Agent;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import org.springframework.expression.EvaluationException;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.ParseException;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.stereotype.Component;

import java.util.Map;

public class ConditionalForwardAgent implements Agent {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final ExpressionParser PARSER = new SpelExpressionParser();

    @Override
    public JsonNode execute(JsonNode input, AgentContext context) {
        String condition = context.getParameters().path("condition").asText("").trim();
        if (condition.isBlank()) {
            throw new IllegalArgumentException("parameters.condition must not be blank");
        }

        boolean matched = evaluate(condition, input);
        context.getLogger().info("Condition [{}] → {}", condition, matched);

        return matched ? input : null;
    }

    private boolean evaluate(String condition, JsonNode input) {
        Map<String, Object> inputMap =
                MAPPER.convertValue(input, new TypeReference<Map<String, Object>>() {});

        // SimpleEvaluationContext allows property access and operators but blocks
        // arbitrary method calls, constructors, and class references.
        SimpleEvaluationContext evalContext = SimpleEvaluationContext
                .forReadOnlyDataBinding()
                .build();
        evalContext.setVariable("input", inputMap);

        Expression expr;
        try {
            expr = PARSER.parseExpression(condition);
        } catch (ParseException e) {
            throw new IllegalArgumentException("Invalid condition expression: " + e.getMessage(), e);
        }

        try {
            Boolean result = expr.getValue(evalContext, Boolean.class);
            return Boolean.TRUE.equals(result);
        } catch (EvaluationException e) {
            throw new IllegalArgumentException(
                    "Condition evaluation failed: " + e.getMessage(), e);
        }
    }

    @Component
    public static class TypeProvider implements AgentTypeProvider {
        @Override
        public AgentTypeDefinition definition() {
            return new AgentTypeDefinition(
                    "conditional-forward", "Conditional Forward",
                    "Evaluates a SpEL condition against the input payload and forwards it if true",
                    ConditionalForwardAgent.class,
                    AgentTypeRegistry.schema("""
                            {
                              "$schema": "https://json-schema.org/draft/2020-12/schema",
                              "type": "object",
                              "description": "Any event payload — the condition can reference any field via #input['field']"
                            }"""),
                    AgentTypeRegistry.schema("""
                            {
                              "$schema": "https://json-schema.org/draft/2020-12/schema",
                              "type": "object",
                              "description": "The original input (only emitted when the condition is true; on false no event is emitted)"
                            }"""),
                    AgentTypeRegistry.schema("""
                            {
                              "condition": "#input['field'] == 'value'"
                            }""")
            );
        }
    }
}
