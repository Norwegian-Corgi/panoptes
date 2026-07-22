package com.norwegiancorgi.panoptes.event;

import com.norwegiancorgi.panoptes.event.exception.EventNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository repository;

    @Mock
    private MongoTemplate mongoTemplate;

    private EventService service;

    @BeforeEach
    void setUp() {
        service = new EventService(repository, mongoTemplate);
    }

    @Test
    void findEvents_returnsResultsFromMongoTemplate() {
        Event event = Event.builder().id("e1").agentName("hello").build();
        when(mongoTemplate.find(any(Query.class), eq(Event.class))).thenReturn(List.of(event));

        List<Event> result = service.findEvents(null, null, null, 10);

        assertThat(result).containsExactly(event);
    }

    @Test
    void findEvents_clampLimit_to1_whenZeroOrNegativeProvided() {
        when(mongoTemplate.find(any(Query.class), eq(Event.class))).thenReturn(List.of());

        service.findEvents(null, null, null, 0);
        service.findEvents(null, null, null, -5);

        ArgumentCaptor<Query> queries = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate, times(2)).find(queries.capture(), eq(Event.class));

        queries.getAllValues().forEach(q -> assertThat(q.getLimit()).isEqualTo(1));
    }

    @Test
    void findEvents_clampLimit_to1000_whenOverMaxProvided() {
        when(mongoTemplate.find(any(Query.class), eq(Event.class))).thenReturn(List.of());

        service.findEvents(null, null, null, 5000);

        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(query.capture(), eq(Event.class));
        assertThat(query.getValue().getLimit()).isEqualTo(1000);
    }

    @Test
    void findEvents_appliesAgentIdFilter_whenProvided() {
        when(mongoTemplate.find(any(Query.class), eq(Event.class))).thenReturn(List.of());

        service.findEvents("agent-123", null, null, 10);

        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(query.capture(), eq(Event.class));
        assertThat(query.getValue().getQueryObject().toJson()).contains("agent-123");
    }

    @Test
    void findEvents_appliesStatusFilter_whenProvided() {
        when(mongoTemplate.find(any(Query.class), eq(Event.class))).thenReturn(List.of());

        service.findEvents(null, EventStatus.FAILED, null, 10);

        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(query.capture(), eq(Event.class));
        assertThat(query.getValue().getQueryObject()).containsKey("status");
    }

    @Test
    void findEvents_appliesSinceFilter_whenProvided() {
        when(mongoTemplate.find(any(Query.class), eq(Event.class))).thenReturn(List.of());
        Instant since = Instant.parse("2026-01-01T00:00:00Z");

        service.findEvents(null, null, since, 10);

        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(query.capture(), eq(Event.class));
        assertThat(query.getValue().getQueryObject()).containsKey("createdAt");
    }

    @Test
    void findById_returnsEvent_whenExists() {
        Event event = Event.builder().id("e1").build();
        when(repository.findById("e1")).thenReturn(Optional.of(event));

        assertThat(service.findById("e1")).isEqualTo(event);
    }

    @Test
    void findById_throwsEventNotFound_whenMissing() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById("missing"))
                .isInstanceOf(EventNotFoundException.class);
    }
}
