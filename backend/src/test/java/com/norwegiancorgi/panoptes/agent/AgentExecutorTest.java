package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.agent.exception.AgentClassLoadException;
import com.norwegiancorgi.panoptes.agent.exception.AgentExecutionException;
import com.norwegiancorgi.panoptes.agent.exception.AgentNotFoundException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentInputException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentOutputException;
import com.norwegiancorgi.panoptes.event.EventRecorder;
import com.norwegiancorgi.panoptes.event.TriggerType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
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

    private static final Path EXAMPLE_JAR = Path.of(
            "..", "sdk", "examples", "hello", "target",
            "hello-example-agent-0.1.0-SNAPSHOT.jar");

    private static final String HELLO_CLASS =
            "com.norwegiancorgi.panoptes.examples.hello.HelloAgent";
    private static final String THROWING_CLASS =
            "com.norwegiancorgi.panoptes.examples.hello.ThrowingAgent";

    @Mock
    private AgentConfigRepository repository;

    @Mock
    private EventRecorder recorder;

    @TempDir
    Path agentsDir;

    private AgentExecutor executor;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws Exception {
        assertThat(EXAMPLE_JAR)
                .as("build sdk/examples/hello before running this test (mvn install)")
                .exists();
        Files.copy(EXAMPLE_JAR, agentsDir.resolve("hello.jar"));
        executor = new AgentExecutor(repository,
                new AgentProperties(agentsDir.toString()), recorder);
    }

    @Test
    void execute_returnsAgentOutput_forValidInputAndOutput() throws Exception {
        AgentConfig config = helloConfig();
        when(repository.findById("id1")).thenReturn(Optional.of(config));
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
        config.setOutputSchema(mapper.readTree("""
                {"type":"object","required":["totally_missing_field"]}
                """));
        when(repository.findById("id1")).thenReturn(Optional.of(config));

        assertThatThrownBy(() -> executor.execute("id1",
                mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL))
                .isInstanceOf(InvalidAgentOutputException.class);
        verify(recorder).recordFailure(eq(config), eq(TriggerType.MANUAL),
                any(), contains("outputSchema"), anyLong());
    }

    @Test
    void execute_recordsFailure_whenClassNotInJar() throws Exception {
        AgentConfig config = helloConfig();
        config.setClassName("com.example.Missing");
        when(repository.findById("id1")).thenReturn(Optional.of(config));

        assertThatThrownBy(() -> executor.execute("id1",
                mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL))
                .isInstanceOf(AgentClassLoadException.class);
        verify(recorder).recordFailure(eq(config), eq(TriggerType.MANUAL),
                any(), contains("Class not found"), anyLong());
    }

    @Test
    void execute_throwsClassLoad_whenClassDoesNotImplementAgent() throws Exception {
        AgentConfig config = helloConfig();
        config.setClassName("java.lang.String");
        when(repository.findById("id1")).thenReturn(Optional.of(config));

        assertThatThrownBy(() -> executor.execute("id1",
                mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL))
                .isInstanceOf(AgentClassLoadException.class)
                .hasMessageContaining("does not implement");
    }

    @Test
    void execute_throwsClassLoad_whenJarFileMissing() throws Exception {
        AgentConfig config = helloConfig();
        config.setJarFile("missing.jar");
        when(repository.findById("id1")).thenReturn(Optional.of(config));

        assertThatThrownBy(() -> executor.execute("id1",
                mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL))
                .isInstanceOf(AgentClassLoadException.class)
                .hasMessageContaining("JAR file not found");
    }

    @Test
    void execute_recordsFailure_whenAgentThrows() throws Exception {
        AgentConfig config = helloConfig();
        config.setClassName(THROWING_CLASS);
        when(repository.findById("id1")).thenReturn(Optional.of(config));

        assertThatThrownBy(() -> executor.execute("id1",
                mapper.readTree("{\"name\":\"x\"}"), TriggerType.MANUAL))
                .isInstanceOf(AgentExecutionException.class);
        verify(recorder).recordFailure(eq(config), eq(TriggerType.MANUAL),
                any(), contains("intentional failure"), anyLong());
    }

    private AgentConfig helloConfig() throws Exception {
        return AgentConfig.builder()
                .id("id1")
                .name("hello")
                .jarFile("hello.jar")
                .className(HELLO_CLASS)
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
