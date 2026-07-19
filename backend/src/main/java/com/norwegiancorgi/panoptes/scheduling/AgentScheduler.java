package com.norwegiancorgi.panoptes.scheduling;

import com.norwegiancorgi.panoptes.agent.AgentConfig;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.TriggerKey;
import org.springframework.stereotype.Component;

@Component
public class AgentScheduler {

    static final String JOB_GROUP = "panoptes";

    private final Scheduler scheduler;

    public AgentScheduler(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    public void schedule(AgentConfig config) {
        if (config.getSchedule() == null || config.getSchedule().isBlank()) {
            return;
        }
        try {
            JobDetail job = JobBuilder.newJob(AgentInvocationJob.class)
                    .withIdentity(jobKey(config.getId()))
                    .usingJobData(AgentInvocationJob.AGENT_ID_KEY, config.getId())
                    .build();
            Trigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity(triggerKey(config.getId()))
                    .forJob(job)
                    .withSchedule(CronScheduleBuilder.cronSchedule(config.getSchedule()))
                    .build();
            scheduler.scheduleJob(job, trigger);
        } catch (SchedulerException e) {
            throw new IllegalStateException(
                    "Failed to schedule agent " + config.getName(), e);
        }
    }

    public void unschedule(String agentId) {
        try {
            scheduler.deleteJob(jobKey(agentId));
        } catch (SchedulerException e) {
            throw new IllegalStateException(
                    "Failed to unschedule agent " + agentId, e);
        }
    }

    public void reschedule(AgentConfig config) {
        unschedule(config.getId());
        schedule(config);
    }

    private JobKey jobKey(String agentId) {
        return JobKey.jobKey("agent." + agentId, JOB_GROUP);
    }

    private TriggerKey triggerKey(String agentId) {
        return TriggerKey.triggerKey("trigger." + agentId, JOB_GROUP);
    }
}
