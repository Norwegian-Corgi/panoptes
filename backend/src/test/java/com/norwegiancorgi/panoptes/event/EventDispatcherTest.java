package com.norwegiancorgi.panoptes.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.agent.AgentConfig;
import com.norwegiancorgi.panoptes.agent.AgentConfigRepository;
import com.norwegiancorgi.panoptes.agent.AgentExecutor;
import com.norwegiancorgi.panoptes.agent.exception.AgentExecutionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventDispatcherTest {

    @Mock
    private AgentConfigRepository repository;

    @Mock
    private AgentExecutor executor;

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void onEvent_invokesEverySubscriber_withChainedTriggerType() throws Exception {
        EventDispatcher dispatcher = new EventDispatcher(repository, executor);
        AgentConfig sub1 = AgentConfig.builder().id("a1").name("sub1").build();
        AgentConfig sub2 = AgentConfig.builder().id("a2").name("sub2").build();
        when(repository.findBySubscribesToContaining("agent.producer"))
                .thenReturn(List.of(sub1, sub2));
        EventMessage msg = new EventMessage("e1", "producer-id", "agent.producer",
                mapper.readTree("{\"foo\":\"bar\"}"));

        dispatcher.onEvent(msg);

        verify(executor).execute(eq("a1"), eq(msg.payload()), eq(TriggerType.CHAINED));
        verify(executor).execute(eq("a2"), eq(msg.payload()), eq(TriggerType.CHAINED));
    }

    @Test
    void onEvent_isNoOp_whenNoSubscribers() throws Exception {
        EventDispatcher dispatcher = new EventDispatcher(repository, executor);
        when(repository.findBySubscribesToContaining("agent.orphan")).thenReturn(List.of());

        dispatcher.onEvent(new EventMessage("e1", "a1", "agent.orphan",
                mapper.createObjectNode()));

        verify(executor, never()).execute(any(), any(), any());
    }

    @Test
    void onEvent_swallowsPerSubscriberFailure_andContinuesWithOthers() throws Exception {
        EventDispatcher dispatcher = new EventDispatcher(repository, executor);
        AgentConfig sub1 = AgentConfig.builder().id("a1").name("failing").build();
        AgentConfig sub2 = AgentConfig.builder().id("a2").name("healthy").build();
        when(repository.findBySubscribesToContaining("agent.producer"))
                .thenReturn(List.of(sub1, sub2));
        when(executor.execute(eq("a1"), any(), eq(TriggerType.CHAINED)))
                .thenThrow(new AgentExecutionException("failing", new RuntimeException("boom")));
        EventMessage msg = new EventMessage("e1", "producer-id", "agent.producer",
                mapper.createObjectNode());

        assertThatCode(() -> dispatcher.onEvent(msg)).doesNotThrowAnyException();
        verify(executor).execute(eq("a2"), any(), eq(TriggerType.CHAINED));
    }
}
