package com.norwegiancorgi.panoptes.scheduling;

import com.norwegiancorgi.panoptes.agent.AgentConfig;
import com.norwegiancorgi.panoptes.agent.AgentConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AgentScheduleInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AgentScheduleInitializer.class);

    private final AgentConfigRepository repository;
    private final AgentScheduler scheduler;

    public AgentScheduleInitializer(AgentConfigRepository repository, AgentScheduler scheduler) {
        this.repository = repository;
        this.scheduler = scheduler;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<AgentConfig> scheduled = repository.findByScheduleNotNull();
        for (AgentConfig config : scheduled) {
            try {
                scheduler.schedule(config);
                log.info("Rehydrated schedule for agent {} ({})",
                        config.getName(), config.getSchedule());
            } catch (RuntimeException e) {
                log.error("Failed to rehydrate schedule for agent {}: {}",
                        config.getName(), e.getMessage());
            }
        }
    }
}
