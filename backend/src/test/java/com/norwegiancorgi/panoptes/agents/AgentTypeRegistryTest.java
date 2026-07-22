package com.norwegiancorgi.panoptes.agents;

import com.norwegiancorgi.panoptes.agent.exception.AgentClassLoadException;
import com.norwegiancorgi.panoptes.agents.builtin.HelloAgent;
import com.norwegiancorgi.panoptes.sdk.Agent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentTypeRegistryTest {

    @Test
    void list_returnsAllProviderDefinitions_inInsertionOrder() {
        AgentTypeDefinition def1 = makeDef("type-a");
        AgentTypeDefinition def2 = makeDef("type-b");

        AgentTypeRegistry registry = new AgentTypeRegistry(List.of(() -> def1, () -> def2));

        assertThat(registry.list()).containsExactly(def1, def2);
    }

    @Test
    void list_returnsEmptyList_whenNoProviders() {
        AgentTypeRegistry registry = new AgentTypeRegistry(List.of());

        assertThat(registry.list()).isEmpty();
    }

    @Test
    void findById_returnsDefinition_whenKnown() {
        AgentTypeDefinition def = makeDef("hello");
        AgentTypeRegistry registry = new AgentTypeRegistry(List.of(() -> def));

        assertThat(registry.findById("hello")).contains(def);
    }

    @Test
    void findById_returnsEmpty_whenUnknown() {
        AgentTypeRegistry registry = new AgentTypeRegistry(List.of());

        assertThat(registry.findById("unknown")).isEmpty();
    }

    @Test
    void instantiate_createsNewInstance_forKnownType() {
        AgentTypeDefinition def = makeDef("hello");
        AgentTypeRegistry registry = new AgentTypeRegistry(List.of(() -> def));

        Agent agent = registry.instantiate("hello");

        assertThat(agent).isInstanceOf(HelloAgent.class);
    }

    @Test
    void instantiate_throwsAgentClassLoad_forUnknownType() {
        AgentTypeRegistry registry = new AgentTypeRegistry(List.of());

        assertThatThrownBy(() -> registry.instantiate("unknown"))
                .isInstanceOf(AgentClassLoadException.class)
                .hasMessageContaining("unknown");
    }

    @Test
    void schema_parsesValidJsonString() {
        var schema = AgentTypeRegistry.schema("{\"type\":\"object\"}");

        assertThat(schema.path("type").asText()).isEqualTo("object");
    }

    @Test
    void schema_throwsIllegalState_forInvalidJsonString() {
        assertThatThrownBy(() -> AgentTypeRegistry.schema("{invalid"))
                .isInstanceOf(IllegalStateException.class);
    }

    private AgentTypeDefinition makeDef(String id) {
        return new AgentTypeDefinition(id, id, "test", HelloAgent.class, null, null, null);
    }
}
