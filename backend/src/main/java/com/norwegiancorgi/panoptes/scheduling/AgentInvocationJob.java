package com.norwegiancorgi.panoptes.scheduling;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.norwegiancorgi.panoptes.agent.AgentExecutor;
import com.norwegiancorgi.panoptes.event.TriggerType;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

public class AgentInvocationJob extends QuartzJobBean {

    static final String AGENT_ID_KEY = "agentId";

    private static final Logger log = LoggerFactory.getLogger(AgentInvocationJob.class);

    @Autowired
    private AgentExecutor executor;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        String agentId = context.getMergedJobDataMap().getString(AGENT_ID_KEY);
        try {
            executor.execute(agentId, JsonNodeFactory.instance.objectNode(),
                    TriggerType.SCHEDULED);
        } catch (RuntimeException e) {
            log.warn("Scheduled invocation of agent {} failed: {}", agentId, e.getMessage());
        }
    }
}
