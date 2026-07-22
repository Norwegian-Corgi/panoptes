package com.norwegiancorgi.panoptes.scheduling;

import com.norwegiancorgi.panoptes.agent.AgentConfig;
import com.norwegiancorgi.panoptes.agent.AgentConfigRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentScheduleInitializerTest {

    @Mock
    private AgentConfigRepository repository;

    @Mock
    private AgentScheduler scheduler;

    @Test
    void run_schedulesAllAgentsWithSchedules() throws Exception {
        AgentConfig a1 = AgentConfig.builder().id("a1").name("one").schedule("0 * * * * ?").build();
        AgentConfig a2 = AgentConfig.builder().id("a2").name("two").schedule("0 */5 * * * ?").build();
        when(repository.findByScheduleNotNull()).thenReturn(List.of(a1, a2));

        new AgentScheduleInitializer(repository, scheduler).run(null);

        verify(scheduler).schedule(a1);
        verify(scheduler).schedule(a2);
    }

    @Test
    void run_isNoOp_whenNoScheduledAgents() throws Exception {
        when(repository.findByScheduleNotNull()).thenReturn(List.of());

        new AgentScheduleInitializer(repository, scheduler).run(null);

        verify(scheduler, never()).schedule(any());
    }

    @Test
    void run_continuesAfterOneScheduleFails_andSchedulesRemainingAgents() throws Exception {
        AgentConfig failing = AgentConfig.builder().id("a1").name("failing").schedule("bad").build();
        AgentConfig ok = AgentConfig.builder().id("a2").name("ok").schedule("0 * * * * ?").build();
        when(repository.findByScheduleNotNull()).thenReturn(List.of(failing, ok));
        doThrow(new IllegalStateException("bad cron")).when(scheduler).schedule(failing);

        assertThatCode(() -> new AgentScheduleInitializer(repository, scheduler).run(null))
                .doesNotThrowAnyException();
        verify(scheduler).schedule(ok);
    }
}
