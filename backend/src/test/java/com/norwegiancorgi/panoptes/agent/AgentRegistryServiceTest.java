package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.agent.dto.AgentConfigRequest;
import com.norwegiancorgi.panoptes.agent.exception.AgentAlreadyExistsException;
import com.norwegiancorgi.panoptes.agent.exception.AgentNotFoundException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentConfigException;
import com.norwegiancorgi.panoptes.agents.AgentTypeDefinition;
import com.norwegiancorgi.panoptes.agents.AgentTypeRegistry;
import com.norwegiancorgi.panoptes.agents.builtin.HelloAgent;
import com.norwegiancorgi.panoptes.scheduling.AgentScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentRegistryServiceTest {

    @Mock
    private AgentConfigRepository repository;

    @Mock
    private AgentTypeRegistry agentTypeRegistry;

    @Mock
    private AgentScheduler scheduler;

    private AgentRegistryService service;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        service = new AgentRegistryService(repository, agentTypeRegistry, scheduler);
        lenient().when(agentTypeRegistry.findById("hello"))
                .thenReturn(Optional.of(knownType("hello")));
    }

    @Test
    void create_persistsAgent_whenRequestIsValid() throws Exception {
        when(repository.existsByName("hello")).thenReturn(false);
        when(repository.save(any(AgentConfig.class))).thenAnswer(inv -> {
            AgentConfig arg = inv.getArgument(0);
            arg.setId("generated-id");
            return arg;
        });

        AgentConfig saved = service.create(validRequest("hello", null));

        assertThat(saved.getId()).isEqualTo("generated-id");
        assertThat(saved.getName()).isEqualTo("hello");
        assertThat(saved.getAgentType()).isEqualTo("hello");
        assertThat(saved.getCreatedBy()).isEqualTo("system");
    }

    @Test
    void create_throwsInvalidConfig_whenAgentTypeIsUnknown() throws Exception {
        when(agentTypeRegistry.findById("unknown-type")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(requestWithType("hello", "unknown-type", null)))
                .isInstanceOf(InvalidAgentConfigException.class)
                .hasMessageContaining("Unknown agent type");
        verify(repository, never()).save(any());
    }

    @Test
    void create_throwsAlreadyExists_whenNameIsTaken() throws Exception {
        when(repository.existsByName("hello")).thenReturn(true);

        assertThatThrownBy(() -> service.create(validRequest("hello", null)))
                .isInstanceOf(AgentAlreadyExistsException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void create_throwsInvalidConfig_whenInputSchemaIsInvalid() throws Exception {
        AgentConfigRequest request = new AgentConfigRequest(
                "hello", null, "hello",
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
    void create_throwsInvalidConfig_whenScheduleIsInvalid() throws Exception {
        assertThatThrownBy(() -> service.create(validRequest("hello", "not-a-cron")))
                .isInstanceOf(InvalidAgentConfigException.class)
                .hasMessageContaining("cron");
        verify(scheduler, never()).schedule(any());
    }

    @Test
    void create_translatesDuplicateKeyException_toAlreadyExists() throws Exception {
        when(repository.existsByName("hello")).thenReturn(false);
        when(repository.save(any(AgentConfig.class))).thenThrow(new DuplicateKeyException("dup"));

        assertThatThrownBy(() -> service.create(validRequest("hello", null)))
                .isInstanceOf(AgentAlreadyExistsException.class);
    }

    @Test
    void create_schedulesAgent_afterSave() throws Exception {
        when(repository.existsByName("hello")).thenReturn(false);
        when(repository.save(any(AgentConfig.class))).thenAnswer(inv -> {
            AgentConfig arg = inv.getArgument(0);
            arg.setId("generated-id");
            return arg;
        });

        AgentConfig saved = service.create(validRequest("hello", "0 */5 * * * ?"));

        assertThat(saved.getSchedule()).isEqualTo("0 */5 * * * ?");
        verify(scheduler).schedule(saved);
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
        AgentConfig existing = AgentConfig.builder().id("id1").name("hello").build();
        when(repository.findById("id1")).thenReturn(Optional.of(existing));
        when(repository.save(any(AgentConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        AgentConfig updated = service.update("id1", validRequest("hello", null));

        assertThat(updated.getName()).isEqualTo("hello");
        assertThat(updated.getAgentType()).isEqualTo("hello");
    }

    @Test
    void update_throwsAlreadyExists_whenRenamingToTakenName() throws Exception {
        AgentConfig existing = AgentConfig.builder().id("id1").name("hello").build();
        when(repository.findById("id1")).thenReturn(Optional.of(existing));
        when(repository.existsByName("renamed")).thenReturn(true);

        assertThatThrownBy(() -> service.update("id1", validRequest("renamed", null)))
                .isInstanceOf(AgentAlreadyExistsException.class);
    }

    @Test
    void update_reschedulesAgent_afterSave() throws Exception {
        AgentConfig existing = AgentConfig.builder().id("id1").name("hello").build();
        when(repository.findById("id1")).thenReturn(Optional.of(existing));
        when(repository.save(any(AgentConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        AgentConfig updated = service.update("id1", validRequest("hello", "0 */10 * * * ?"));

        verify(scheduler).reschedule(updated);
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

    private JsonNode validSchema() throws Exception {
        return mapper.readTree("""
                {"type":"object","properties":{"message":{"type":"string"}}}
                """);
    }

    private AgentConfigRequest validRequest(String name, String schedule) throws Exception {
        return requestWithType(name, "hello", schedule);
    }

    private AgentConfigRequest requestWithType(String name, String agentType, String schedule) throws Exception {
        return new AgentConfigRequest(
                name, "test agent", agentType,
                null, validSchema(), validSchema(), List.of(), schedule
        );
    }

    private AgentTypeDefinition knownType(String id) {
        return new AgentTypeDefinition(id, id, "test", HelloAgent.class, null, null, null);
    }
}
