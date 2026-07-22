package com.norwegiancorgi.panoptes.agents;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.agent.exception.AgentClassLoadException;
import com.norwegiancorgi.panoptes.sdk.Agent;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AgentTypeRegistry {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Map<String, AgentTypeDefinition> types;

    public AgentTypeRegistry(List<AgentTypeProvider> providers) {
        LinkedHashMap<String, AgentTypeDefinition> map = new LinkedHashMap<>();
        for (AgentTypeProvider provider : providers) {
            AgentTypeDefinition def = provider.definition();
            map.put(def.id(), def);
        }
        this.types = Collections.unmodifiableMap(map);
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

    public static JsonNode schema(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid built-in schema: " + e.getMessage(), e);
        }
    }
}
