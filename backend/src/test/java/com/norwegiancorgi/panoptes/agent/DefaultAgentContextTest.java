package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultAgentContextTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void getAgentName_returnsConfigName() {
        AgentConfig config = AgentConfig.builder().name("my-agent").build();

        assertThat(new DefaultAgentContext(config).getAgentName()).isEqualTo("my-agent");
    }

    @Test
    void getParameters_returnsConfigParameters() throws Exception {
        AgentConfig config = AgentConfig.builder()
                .name("my-agent")
                .parameters(mapper.readTree("{\"key\":\"value\"}"))
                .build();

        assertThat(new DefaultAgentContext(config).getParameters().path("key").asText())
                .isEqualTo("value");
    }

    @Test
    void getParameters_returnsEmptyObject_whenParametersIsNull() {
        AgentConfig config = AgentConfig.builder().name("my-agent").build();
        var ctx = new DefaultAgentContext(config);

        assertThat(ctx.getParameters().isObject()).isTrue();
        assertThat(ctx.getParameters().isEmpty()).isTrue();
    }

    @Test
    void getLogger_isScopedToAgentName() {
        AgentConfig config = AgentConfig.builder().name("my-agent").build();

        assertThat(new DefaultAgentContext(config).getLogger().getName())
                .isEqualTo("agent.my-agent");
    }
}
