package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.norwegiancorgi.panoptes.agent.exception.AgentClassLoadException;
import com.norwegiancorgi.panoptes.agent.exception.AgentExecutionException;
import com.norwegiancorgi.panoptes.agent.exception.AgentNotFoundException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentInputException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentOutputException;
import com.norwegiancorgi.panoptes.agents.AgentTypeRegistry;
import com.norwegiancorgi.panoptes.event.EventRecorder;
import com.norwegiancorgi.panoptes.event.TriggerType;
import com.norwegiancorgi.panoptes.sdk.Agent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentExecutorTest {

    @Mock
    private AgentConfigRepository repository;

    @Mock
    private AgentTypeRegistry agentTypeRegistry;

    @Mock
    private EventRecorder recorder;

    private AgentExecutor executor;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        executor = new AgentExecutor(repository, agentTypeRegistry, recorder);
    }

    @Test
    void execute_returnsAgentOutput_forValidInputAndOutput() throws Exception {
        AgentConfig config = helloConfig();
        when(repository.findById("id1")).thenReturn(Optional.of(config));
        Agent agent = (input, ctx) -> {
            String greeting = ctx.getParameters().path("greeting").asText("Hello");
            String name = input.path("name").asText("world");
            return mapper.readTree("{\"message\":\"" + greeting + ", " + name + "\"}");
        };
        when(agentTypeRegistry.instantiate("hello")).thenReturn(agent);

        JsonNode input = mapper.readTree("{\"name\":\"panoptes\"}");
        JsonNode output = executor.execute("id1", input, TriggerType.MANUAL);

        assertThat(output.path("message").asText()).isEqualTo("hi, panoptes");
        verify(recorder).recordSuccess(eq(config), eq(TriggerType.MANUAL),
                eq(input), eq(output), anyLong());
        verify(recorder, never()).recordFailure(any(), any(), any(), any(), anyLong());
    }

    @Test
    void execute_throwsAgentNotFound_whenIdMissing() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> executor.execute("missing", mapper.createObjectNode(), TriggerType.MANUAL))
                .isInstanceOf(AgentNotFoundException.class);
        verifyNoInteractions(recorder);
    }

    @Test
    void execute_recordsFailure_whenInputSchemaViolated() throws Exception {
        AgentConfig config = helloConfig();
        when(repository.findById("id1")).thenReturn(Optional.of(config));
        JsonNode input = mapper.readTree("{}");

        assertThatThrownBy(() -> executor.execute("id1", input, TriggerType.MANUAL))
                .isInstanceOf(InvalidAgentInputException.class);
        verify(recorder).recordFailure(eq(config), eq(TriggerType.MANUAL),
                eq(input), contains("inputSchema"), anyLong());
    }

    @Test
    void execute_recordsFailure_whenOutputSchemaViolated() throws Exception {
        AgentConfig config = helloConfig();
        config.setOutputSchema(mapper.readTree(
                "{\"type\":\"object\",\"required\":[\"totally_missing_field\"]}"));
        when(repository.findById("id1")).thenReturn(Optional.of(config));
        when(agentTypeRegistry.instantiate("hello"))
                .thenReturn((input, ctx) -> mapper.readTree("{\"message\":\"hi\"}"));

        assertThatThrownBy(() -> executor.execute("id1",
                mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL))
                .isInstanceOf(InvalidAgentOutputException.class);
        verify(recorder).recordFailure(eq(config), eq(TriggerType.MANUAL),
                any(), contains("outputSchema"), anyLong());
    }

    @Test
    void execute_recordsFailure_whenAgentTypeUnknown() throws Exception {
        AgentConfig config = helloConfig();
        when(repository.findById("id1")).thenReturn(Optional.of(config));
        when(agentTypeRegistry.instantiate("hello"))
                .thenThrow(new AgentClassLoadException("hello", "Unknown agent type: hello"));

        assertThatThrownBy(() -> executor.execute("id1",
                mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL))
                .isInstanceOf(AgentClassLoadException.class);
        verify(recorder).recordFailure(eq(config), eq(TriggerType.MANUAL),
                any(), contains("Unknown agent type"), anyLong());
    }

    @Test
    void execute_recordsFailure_whenAgentThrows() throws Exception {
        AgentConfig config = helloConfig();
        when(repository.findById("id1")).thenReturn(Optional.of(config));
        when(agentTypeRegistry.instantiate("hello")).thenReturn((input, ctx) -> {
            throw new IllegalStateException("intentional failure");
        });

        assertThatThrownBy(() -> executor.execute("id1",
                mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL))
                .isInstanceOf(AgentExecutionException.class);
        verify(recorder).recordFailure(eq(config), eq(TriggerType.MANUAL),
                any(), contains("intentional failure"), anyLong());
    }

    @Test
    void execute_recordsSkipped_whenAgentReturnsNull() throws Exception {
        AgentConfig config = helloConfig();
        when(repository.findById("id1")).thenReturn(Optional.of(config));
        when(agentTypeRegistry.instantiate("hello")).thenReturn((input, ctx) -> null);

        JsonNode input = mapper.readTree("{\"name\":\"x\"}");
        JsonNode output = executor.execute("id1", input, TriggerType.MANUAL);

        assertThat(output).isNull();
        verify(recorder).recordSkipped(eq(config), eq(TriggerType.MANUAL),
                eq(input), anyLong());
        verify(recorder, never()).recordSuccess(any(), any(), any(), any(), anyLong());
        verify(recorder, never()).recordFailure(any(), any(), any(), any(), anyLong());
    }

    @Test
    void execute_skipsOutputSchemaValidation_whenAgentReturnsNull() throws Exception {
        AgentConfig config = helloConfig();
        config.setOutputSchema(mapper.readTree(
                "{\"type\":\"object\",\"required\":[\"totally_missing_field\"]}"));
        when(repository.findById("id1")).thenReturn(Optional.of(config));
        when(agentTypeRegistry.instantiate("hello")).thenReturn((input, ctx) -> null);

        JsonNode output = executor.execute("id1",
                mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL);

        assertThat(output).isNull();
        verify(recorder).recordSkipped(any(), eq(TriggerType.MANUAL), any(), anyLong());
    }

    @Test
    void execute_passesParametersToAgent_viaContext() throws Exception {
        AgentConfig config = helloConfig();
        when(repository.findById("id1")).thenReturn(Optional.of(config));

        JsonNode[] capturedParams = new JsonNode[1];
        when(agentTypeRegistry.instantiate("hello")).thenReturn((input, ctx) -> {
            capturedParams[0] = ctx.getParameters();
            return JsonNodeFactory.instance.objectNode().put("message", "ok");
        });

        executor.execute("id1", mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL);

        assertThat(capturedParams[0].path("greeting").asText()).isEqualTo("hi");
    }

    private AgentConfig helloConfig() throws Exception {
        return AgentConfig.builder()
                .id("id1")
                .name("hello")
                .agentType("hello")
                .parameters(mapper.readTree("{\"greeting\":\"hi\"}"))
                .inputSchema(mapper.readTree("""
                        {"type":"object","properties":{"name":{"type":"string"}},"required":["name"]}
                        """))
                .outputSchema(mapper.readTree("""
                        {"type":"object","properties":{"message":{"type":"string"}},"required":["message"]}
                        """))
                .build();
    }
}
