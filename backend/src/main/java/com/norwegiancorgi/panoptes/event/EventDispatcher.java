package com.norwegiancorgi.panoptes.event;

import com.norwegiancorgi.panoptes.agent.AgentConfig;
import com.norwegiancorgi.panoptes.agent.AgentConfigRepository;
import com.norwegiancorgi.panoptes.agent.AgentExecutor;
import com.norwegiancorgi.panoptes.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EventDispatcher {

    private static final Logger log = LoggerFactory.getLogger(EventDispatcher.class);

    private final AgentConfigRepository agentRepository;
    private final AgentExecutor executor;

    public EventDispatcher(AgentConfigRepository agentRepository, AgentExecutor executor) {
        this.agentRepository = agentRepository;
        this.executor = executor;
    }

    @RabbitListener(queues = RabbitConfig.DISPATCHER_QUEUE, concurrency = "1-5")
    public void onEvent(EventMessage message) {
        List<AgentConfig> subscribers =
                agentRepository.findBySubscribesToContaining(message.eventType());
        if (subscribers.isEmpty()) {
            return;
        }
        log.debug("Dispatching event {} ({}) to {} subscriber(s)",
                message.sourceEventId(), message.eventType(), subscribers.size());
        for (AgentConfig subscriber : subscribers) {
            invokeSafely(subscriber, message);
        }
    }

    private void invokeSafely(AgentConfig subscriber, EventMessage message) {
        try {
            executor.execute(subscriber.getId(), message.payload(), TriggerType.CHAINED);
        } catch (RuntimeException e) {
            log.warn("Chained invocation of agent {} for event {} failed: {}",
                    subscriber.getName(), message.sourceEventId(), e.getMessage());
        }
    }
}
