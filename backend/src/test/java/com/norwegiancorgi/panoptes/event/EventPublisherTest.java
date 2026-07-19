package com.norwegiancorgi.panoptes.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.config.RabbitConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void publish_sendsMessageToEventsExchange_withRoutingKeyMatchingEventType() throws Exception {
        EventPublisher publisher = new EventPublisher(rabbitTemplate);
        Event event = Event.builder()
                .id("e1")
                .agentId("a1")
                .agentName("hello")
                .eventType("agent.hello")
                .status(EventStatus.SUCCESS)
                .payload(mapper.readTree("{\"message\":\"hi\"}"))
                .createdAt(Instant.now())
                .build();

        publisher.publish(event);

        ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(
                eq(RabbitConfig.EVENTS_EXCHANGE),
                eq("agent.hello"),
                body.capture());
        assertThat(body.getValue()).isInstanceOf(EventMessage.class);
        EventMessage message = (EventMessage) body.getValue();
        assertThat(message.sourceEventId()).isEqualTo("e1");
        assertThat(message.sourceAgentId()).isEqualTo("a1");
        assertThat(message.eventType()).isEqualTo("agent.hello");
        assertThat(message.payload().path("message").asText()).isEqualTo("hi");
    }

    @Test
    void publish_swallowsAmqpFailure_soChainingErrorDoesNotBreakRecorder() {
        EventPublisher publisher = new EventPublisher(rabbitTemplate);
        Event event = Event.builder().id("e1").eventType("agent.x").build();
        doThrow(new AmqpException("boom")).when(rabbitTemplate)
                .convertAndSend(eq(RabbitConfig.EVENTS_EXCHANGE), eq("agent.x"), (Object) org.mockito.ArgumentMatchers.any());

        assertThatCode(() -> publisher.publish(event)).doesNotThrowAnyException();
    }
}
