package com.norwegiancorgi.panoptes.agents.builtin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.norwegiancorgi.panoptes.agents.AgentTypeDefinition;
import com.norwegiancorgi.panoptes.agents.AgentTypeProvider;
import com.norwegiancorgi.panoptes.agents.AgentTypeRegistry;
import com.norwegiancorgi.panoptes.sdk.Agent;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import org.springframework.stereotype.Component;

public class HelloAgent implements Agent {

    @Override
    public JsonNode execute(JsonNode input, AgentContext context) {
        String name = input.path("name").asText("world");
        String greeting = context.getParameters().path("greeting").asText("Hello");

        context.getLogger().info("greeting {}", name);

        ObjectNode out = JsonNodeFactory.instance.objectNode();
        out.put("message", greeting + ", " + name);
        return out;
    }

    @Component
    public static class TypeProvider implements AgentTypeProvider {
        @Override
        public AgentTypeDefinition definition() {
            return new AgentTypeDefinition(
                    "hello", "Hello", "Returns a greeting message",
                    HelloAgent.class,
                    AgentTypeRegistry.schema("""
                            {
                              "$schema": "https://json-schema.org/draft/2020-12/schema",
                              "type": "object",
                              "properties": {
                                "name": { "type": "string", "description": "Name to greet" }
                              }
                            }"""),
                    AgentTypeRegistry.schema("""
                            {
                              "$schema": "https://json-schema.org/draft/2020-12/schema",
                              "type": "object",
                              "properties": {
                                "message": { "type": "string" }
                              },
                              "required": ["message"]
                            }"""),
                    AgentTypeRegistry.schema("""
                            {
                              "greeting": "Hello"
                            }""")
            );
        }
    }
}
