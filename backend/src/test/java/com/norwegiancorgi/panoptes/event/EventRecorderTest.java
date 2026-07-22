package com.norwegiancorgi.panoptes.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.agent.AgentConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventRecorderTest {

    @Mock
    private EventRepository repository;

    @Mock
    private EventPublisher publisher;

    private EventRecorder recorder;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        recorder = new EventRecorder(repository, publisher);
    }

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordSuccess_savesEventWithSuccessStatus() throws Exception {
        AgentConfig config = AgentConfig.builder().id("a1").name("hello").build();
        JsonNode input = mapper.readTree("{\"name\":\"world\"}");
        JsonNode payload = mapper.readTree("{\"message\":\"hi, world\"}");
        when(repository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        recorder.recordSuccess(config, TriggerType.MANUAL, input, payload, 100L);

        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(repository).save(captor.capture());
        Event saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EventStatus.SUCCESS);
        assertThat(saved.getAgentId()).isEqualTo("a1");
        assertThat(saved.getAgentName()).isEqualTo("hello");
        assertThat(saved.getEventType()).isEqualTo("agent.hello");
        assertThat(saved.getTriggerType()).isEqualTo(TriggerType.MANUAL);
        assertThat(saved.getPayload()).isEqualTo(payload);
        assertThat(saved.getInput()).isEqualTo(input);
        assertThat(saved.getDurationMs()).isEqualTo(100L);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void recordSuccess_publishesEventAfterSave() throws Exception {
        AgentConfig config = AgentConfig.builder().id("a1").name("hello").build();
        Event savedEvent = Event.builder().id("e1").status(EventStatus.SUCCESS).build();
        when(repository.save(any(Event.class))).thenReturn(savedEvent);

        Event result = recorder.recordSuccess(config, TriggerType.MANUAL,
                mapper.createObjectNode(), mapper.createObjectNode(), 0L);

        verify(publisher).publish(savedEvent);
        assertThat(result).isSameAs(savedEvent);
    }

    @Test
    void recordSuccess_stampsTriggeredBy_fromSecurityContext() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "alice", null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        AgentConfig config = AgentConfig.builder().id("a1").name("hello").build();
        when(repository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        recorder.recordSuccess(config, TriggerType.MANUAL,
                mapper.createObjectNode(), mapper.createObjectNode(), 0L);

        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getTriggeredBy()).isEqualTo("alice");
    }

    @Test
    void recordSkipped_savesEventWithSkippedStatus_andDoesNotPublish() throws Exception {
        AgentConfig config = AgentConfig.builder().id("a1").name("cf").build();
        JsonNode input = mapper.readTree("{\"count\":3}");
        when(repository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        recorder.recordSkipped(config, TriggerType.CHAINED, input, 12L);

        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(repository).save(captor.capture());
        Event saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EventStatus.SKIPPED);
        assertThat(saved.getEventType()).isEqualTo("agent.cf");
        assertThat(saved.getTriggerType()).isEqualTo(TriggerType.CHAINED);
        assertThat(saved.getInput()).isEqualTo(input);
        assertThat(saved.getDurationMs()).isEqualTo(12L);
        assertThat(saved.getPayload()).isNull();
        assertThat(saved.getErrorMessage()).isNull();
        verifyNoInteractions(publisher);
    }

    @Test
    void recordFailure_savesEventWithFailedStatus_andDoesNotPublish() throws Exception {
        AgentConfig config = AgentConfig.builder().id("a1").name("hello").build();
        JsonNode input = mapper.readTree("{\"x\":1}");
        when(repository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        recorder.recordFailure(config, TriggerType.SCHEDULED, input, "something went wrong", 50L);

        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(repository).save(captor.capture());
        Event saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EventStatus.FAILED);
        assertThat(saved.getErrorMessage()).isEqualTo("something went wrong");
        assertThat(saved.getTriggerType()).isEqualTo(TriggerType.SCHEDULED);
        assertThat(saved.getDurationMs()).isEqualTo(50L);
        assertThat(saved.getPayload()).isNull();
        verifyNoInteractions(publisher);
    }
}
