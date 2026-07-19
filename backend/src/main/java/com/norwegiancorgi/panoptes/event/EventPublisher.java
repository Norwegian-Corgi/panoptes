package com.norwegiancorgi.panoptes.event;

import com.norwegiancorgi.panoptes.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public EventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(Event event) {
        EventMessage message = new EventMessage(
                event.getId(),
                event.getAgentId(),
                event.getEventType(),
                event.getPayload()
        );
        try {
            rabbitTemplate.convertAndSend(
                    RabbitConfig.EVENTS_EXCHANGE,
                    event.getEventType(),
                    message);
        } catch (AmqpException e) {
            log.warn("Failed to publish event {} to RabbitMQ; chained subscribers will not fire",
                    event.getId(), e);
        }
    }
}
