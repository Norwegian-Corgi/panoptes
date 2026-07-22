package com.norwegiancorgi.panoptes.agents;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.agent.exception.AgentClassLoadException;
import com.norwegiancorgi.panoptes.agents.builtin.ConditionalForwardAgent;
import com.norwegiancorgi.panoptes.agents.builtin.HelloAgent;
import com.norwegiancorgi.panoptes.agents.builtin.HttpGetAgent;
import com.norwegiancorgi.panoptes.sdk.Agent;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AgentTypeRegistry {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Map<String, AgentTypeDefinition> types = new LinkedHashMap<>();

    public AgentTypeRegistry() {
        register("hello", "Hello", "Returns a greeting message",
                HelloAgent.class,
                schema("""
                        {
                          "$schema": "https://json-schema.org/draft/2020-12/schema",
                          "type": "object",
                          "properties": {
                            "name": { "type": "string", "description": "Name to greet" }
                          }
                        }"""),
                schema("""
                        {
                          "$schema": "https://json-schema.org/draft/2020-12/schema",
                          "type": "object",
                          "properties": {
                            "message": { "type": "string" }
                          },
                          "required": ["message"]
                        }"""),
                schema("""
                        {
                          "greeting": "Hello"
                        }""")
        );

        register("conditional-forward", "Conditional Forward",
                "Evaluates a SpEL condition against the input payload and forwards it if true",
                ConditionalForwardAgent.class,
                schema("""
                        {
                          "$schema": "https://json-schema.org/draft/2020-12/schema",
                          "type": "object",
                          "description": "Any event payload — the condition can reference any field via #input['field']"
                        }"""),
                schema("""
                        {
                          "$schema": "https://json-schema.org/draft/2020-12/schema",
                          "type": "object",
                          "description": "Either the original input (forwarded) or {forwarded: false} (filtered)"
                        }"""),
                schema("""
                        {
                          "condition": "#input['field'] == 'value'"
                        }""")
        );

        register("http-get", "HTTP GET", "Makes an HTTP GET request and returns the response",
                HttpGetAgent.class,
                schema("""
                        {
                          "$schema": "https://json-schema.org/draft/2020-12/schema",
                          "type": "object",
                          "properties": {
                            "url": { "type": "string", "description": "Full URL to GET" },
                            "path": { "type": "string", "description": "Path appended to baseUrl from parameters" },
                            "queryParams": {
                              "type": "object",
                              "additionalProperties": { "type": "string" }
                            },
                            "headers": {
                              "type": "object",
                              "additionalProperties": { "type": "string" }
                            }
                          }
                        }"""),
                schema("""
                        {
                          "$schema": "https://json-schema.org/draft/2020-12/schema",
                          "type": "object",
                          "properties": {
                            "status": { "type": "integer" },
                            "headers": { "type": "object" },
                            "body": {}
                          },
                          "required": ["status", "headers", "body"]
                        }"""),
                schema("""
                        {
                          "baseUrl": "",
                          "defaultQueryParams": {},
                          "defaultHeaders": {},
                          "timeoutMs": 10000,
                          "followRedirects": true
                        }""")
        );
    }

    public List<AgentTypeDefinition> list() {
        return List.copyOf(types.values());
    }

    public Optional<AgentTypeDefinition> findById(String id) {
        return Optional.ofNullable(types.get(id));
    }

    public Agent instantiate(String id) {
        AgentTypeDefinition def = findById(id)
                .orElseThrow(() -> new AgentClassLoadException(id, "Unknown agent type: " + id));
        try {
            return def.agentClass().getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new AgentClassLoadException(id,
                    "Failed to instantiate agent type: " + id, e);
        }
    }

    private void register(String id, String displayName, String description,
                          Class<? extends Agent> agentClass,
                          JsonNode inputSchema, JsonNode outputSchema, JsonNode defaultParameters) {
        types.put(id, new AgentTypeDefinition(id, displayName, description,
                agentClass, inputSchema, outputSchema, defaultParameters));
    }

    private static JsonNode schema(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid built-in schema: " + e.getMessage(), e);
        }
    }
}
