package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.agent.dto.AgentConfigRequest;
import com.norwegiancorgi.panoptes.agent.exception.AgentAlreadyExistsException;
import com.norwegiancorgi.panoptes.agent.exception.AgentNotFoundException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentConfigException;
import com.norwegiancorgi.panoptes.scheduling.AgentScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentRegistryServiceTest {

    @Mock
    private AgentConfigRepository repository;

    @Mock
    private AgentScheduler scheduler;

    @TempDir
    Path tempAgentsDir;

    private AgentRegistryService service;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        service = new AgentRegistryService(repository,
                new AgentProperties(tempAgentsDir.toString()), scheduler);
    }

    @Test
    void create_persistsAgent_whenRequestIsValid() throws Exception {
        createJar("hello.jar");
        AgentConfigRequest request = validRequest("hello", "hello.jar");
        when(repository.existsByName("hello")).thenReturn(false);
        when(repository.save(any(AgentConfig.class))).thenAnswer(inv -> {
            AgentConfig arg = inv.getArgument(0);
            arg.setId("generated-id");
            return arg;
        });

        AgentConfig saved = service.create(request);

        assertThat(saved.getId()).isEqualTo("generated-id");
        assertThat(saved.getName()).isEqualTo("hello");
        assertThat(saved.getCreatedBy()).isEqualTo("system");
    }

    @Test
    void create_throwsAlreadyExists_whenNameIsTaken() throws Exception {
        createJar("hello.jar");
        when(repository.existsByName("hello")).thenReturn(true);

        assertThatThrownBy(() -> service.create(validRequest("hello", "hello.jar")))
                .isInstanceOf(AgentAlreadyExistsException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void create_throwsInvalidConfig_whenJarFileMissing() throws Exception {
        assertThatThrownBy(() -> service.create(validRequest("hello", "missing.jar")))
                .isInstanceOf(InvalidAgentConfigException.class)
                .hasMessageContaining("JAR file not found");
    }

    @Test
    void create_throwsInvalidConfig_whenInputSchemaIsInvalid() throws Exception {
        createJar("hello.jar");
        AgentConfigRequest request = new AgentConfigRequest(
                "hello", null, "hello.jar", "com.example.Agent",
                null,
                mapper.readTree("{\"type\": \"not-a-real-type\"}"),
                validSchema(),
                List.of(),
                null
        );

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(InvalidAgentConfigException.class)
                .hasMessageContaining("inputSchema");
    }

    @Test
    void create_translatesDuplicateKeyException_toAlreadyExists() throws Exception {
        createJar("hello.jar");
        when(repository.existsByName("hello")).thenReturn(false);
        when(repository.save(any(AgentConfig.class))).thenThrow(new DuplicateKeyException("dup"));

        assertThatThrownBy(() -> service.create(validRequest("hello", "hello.jar")))
                .isInstanceOf(AgentAlreadyExistsException.class);
    }

    @Test
    void findById_returnsAgent_whenExists() {
        AgentConfig existing = AgentConfig.builder().id("id1").name("hello").build();
        when(repository.findById("id1")).thenReturn(Optional.of(existing));

        assertThat(service.findById("id1")).isEqualTo(existing);
    }

    @Test
    void findById_throwsNotFound_whenMissing() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById("missing"))
                .isInstanceOf(AgentNotFoundException.class);
    }

    @Test
    void update_replacesFields_whenAgentExists() throws Exception {
        createJar("new.jar");
        AgentConfig existing = AgentConfig.builder().id("id1").name("hello").build();
        when(repository.findById("id1")).thenReturn(Optional.of(existing));
        when(repository.save(any(AgentConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        AgentConfigRequest request = validRequest("hello", "new.jar");
        AgentConfig updated = service.update("id1", request);

        assertThat(updated.getJarFile()).isEqualTo("new.jar");
        assertThat(updated.getName()).isEqualTo("hello");
    }

    @Test
    void update_throwsAlreadyExists_whenRenamingToTakenName() throws Exception {
        createJar("hello.jar");
        AgentConfig existing = AgentConfig.builder().id("id1").name("hello").build();
        when(repository.findById("id1")).thenReturn(Optional.of(existing));
        when(repository.existsByName("renamed")).thenReturn(true);

        assertThatThrownBy(() -> service.update("id1", validRequest("renamed", "hello.jar")))
                .isInstanceOf(AgentAlreadyExistsException.class);
    }

    @Test
    void delete_removesAgent_whenExists() {
        when(repository.existsById("id1")).thenReturn(true);

        service.delete("id1");

        verify(scheduler).unschedule("id1");
        verify(repository).deleteById("id1");
    }

    @Test
    void delete_throwsNotFound_whenMissing() {
        when(repository.existsById("missing")).thenReturn(false);

        assertThatThrownBy(() -> service.delete("missing"))
                .isInstanceOf(AgentNotFoundException.class);
        verify(scheduler, never()).unschedule(any());
    }

    @Test
    void create_schedulesAgent_afterSave() throws Exception {
        createJar("hello.jar");
        AgentConfigRequest request = validRequest("hello", "hello.jar", "0 */5 * * * ?");
        when(repository.existsByName("hello")).thenReturn(false);
        when(repository.save(any(AgentConfig.class))).thenAnswer(inv -> {
            AgentConfig arg = inv.getArgument(0);
            arg.setId("generated-id");
            return arg;
        });

        AgentConfig saved = service.create(request);

        assertThat(saved.getSchedule()).isEqualTo("0 */5 * * * ?");
        verify(scheduler).schedule(saved);
    }

    @Test
    void create_throwsInvalidConfig_whenCronIsInvalid() throws Exception {
        createJar("hello.jar");
        AgentConfigRequest request = validRequest("hello", "hello.jar", "not a cron");

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(InvalidAgentConfigException.class)
                .hasMessageContaining("cron");
        verify(scheduler, never()).schedule(any());
    }

    @Test
    void update_reschedulesAgent_afterSave() throws Exception {
        createJar("hello.jar");
        AgentConfig existing = AgentConfig.builder().id("id1").name("hello").build();
        when(repository.findById("id1")).thenReturn(Optional.of(existing));
        when(repository.save(any(AgentConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        AgentConfig updated = service.update("id1", validRequest("hello", "hello.jar", "0 */10 * * * ?"));

        verify(scheduler).reschedule(updated);
    }

    private JsonNode validSchema() throws Exception {
        return mapper.readTree("""
                {
                  "type": "object",
                  "properties": {
                    "message": { "type": "string" }
                  }
                }
                """);
    }

    private AgentConfigRequest validRequest(String name, String jarFile) throws Exception {
        return validRequest(name, jarFile, null);
    }

    private AgentConfigRequest validRequest(String name, String jarFile, String schedule) throws Exception {
        return new AgentConfigRequest(
                name,
                "test agent",
                jarFile,
                "com.example.TestAgent",
                null,
                validSchema(),
                validSchema(),
                List.of(),
                schedule
        );
    }

    private void createJar(String name) throws IOException {
        Files.writeString(tempAgentsDir.resolve(name), "fake jar contents");
    }
}
