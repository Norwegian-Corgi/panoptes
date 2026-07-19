package com.norwegiancorgi.panoptes.scheduling;

import com.norwegiancorgi.panoptes.agent.AgentConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.CronTrigger;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.Trigger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AgentSchedulerTest {

    @Mock
    private Scheduler quartzScheduler;

    @Test
    void schedule_isNoOp_whenScheduleIsNull() throws Exception {
        AgentScheduler agentScheduler = new AgentScheduler(quartzScheduler);
        AgentConfig config = AgentConfig.builder().id("a1").name("hello").schedule(null).build();

        agentScheduler.schedule(config);

        verify(quartzScheduler, never()).scheduleJob(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(Trigger.class));
    }

    @Test
    void schedule_registersJobAndCronTrigger_whenScheduleIsSet() throws Exception {
        AgentScheduler agentScheduler = new AgentScheduler(quartzScheduler);
        AgentConfig config = AgentConfig.builder()
                .id("a1").name("hello").schedule("0 */5 * * * ?").build();

        agentScheduler.schedule(config);

        ArgumentCaptor<JobDetail> job = ArgumentCaptor.forClass(JobDetail.class);
        ArgumentCaptor<Trigger> trigger = ArgumentCaptor.forClass(Trigger.class);
        verify(quartzScheduler).scheduleJob(job.capture(), trigger.capture());

        assertThat(job.getValue().getKey().getName()).isEqualTo("agent.a1");
        assertThat(job.getValue().getKey().getGroup()).isEqualTo("panoptes");
        assertThat(job.getValue().getJobDataMap().getString("agentId")).isEqualTo("a1");
        assertThat(trigger.getValue()).isInstanceOf(CronTrigger.class);
        assertThat(((CronTrigger) trigger.getValue()).getCronExpression()).isEqualTo("0 */5 * * * ?");
    }

    @Test
    void unschedule_deletesJobByKey() throws Exception {
        AgentScheduler agentScheduler = new AgentScheduler(quartzScheduler);

        agentScheduler.unschedule("a1");

        ArgumentCaptor<JobKey> key = ArgumentCaptor.forClass(JobKey.class);
        verify(quartzScheduler).deleteJob(key.capture());
        assertThat(key.getValue().getName()).isEqualTo("agent.a1");
        assertThat(key.getValue().getGroup()).isEqualTo("panoptes");
    }

    @Test
    void reschedule_deletesThenAddsJob() throws Exception {
        AgentScheduler agentScheduler = new AgentScheduler(quartzScheduler);
        AgentConfig config = AgentConfig.builder()
                .id("a1").name("hello").schedule("0 */5 * * * ?").build();

        agentScheduler.reschedule(config);

        verify(quartzScheduler).deleteJob(org.mockito.ArgumentMatchers.any(JobKey.class));
        verify(quartzScheduler).scheduleJob(org.mockito.ArgumentMatchers.any(JobDetail.class),
                org.mockito.ArgumentMatchers.any(Trigger.class));
    }
}
