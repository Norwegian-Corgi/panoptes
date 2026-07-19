package com.norwegiancorgi.panoptes.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.event.exception.EventNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser("root")
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private EventService service;

    @Test
    void list_returnsEvents_withDefaultLimit100() throws Exception {
        when(service.findEvents(any(), any(), any(), anyInt()))
                .thenReturn(List.of(fixture("e1", "hello", EventStatus.SUCCESS)));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("e1"))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"));

        ArgumentCaptor<Integer> limit = ArgumentCaptor.forClass(Integer.class);
        verify(service).findEvents(any(), any(), any(), limit.capture());
        assertThat(limit.getValue()).isEqualTo(100);
    }

    @Test
    void list_passesFiltersToService() throws Exception {
        when(service.findEvents(any(), any(), any(), anyInt())).thenReturn(List.of());

        mockMvc.perform(get("/api/events")
                        .param("agentId", "a1")
                        .param("status", "FAILED")
                        .param("since", "2026-07-19T10:00:00Z")
                        .param("limit", "25"))
                .andExpect(status().isOk());

        ArgumentCaptor<String> agentId = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<EventStatus> status = ArgumentCaptor.forClass(EventStatus.class);
        ArgumentCaptor<Instant> since = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Integer> limit = ArgumentCaptor.forClass(Integer.class);

        verify(service).findEvents(agentId.capture(), status.capture(),
                since.capture(), limit.capture());
        assertThat(agentId.getValue()).isEqualTo("a1");
        assertThat(status.getValue()).isEqualTo(EventStatus.FAILED);
        assertThat(since.getValue()).isEqualTo(Instant.parse("2026-07-19T10:00:00Z"));
        assertThat(limit.getValue()).isEqualTo(25);
    }

    @Test
    void get_returnsEvent() throws Exception {
        when(service.findById("e1")).thenReturn(fixture("e1", "hello", EventStatus.SUCCESS));

        mockMvc.perform(get("/api/events/e1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("e1"))
                .andExpect(jsonPath("$.agentName").value("hello"));
    }

    @Test
    void get_returns404_whenMissing() throws Exception {
        when(service.findById("missing")).thenThrow(new EventNotFoundException("missing"));

        mockMvc.perform(get("/api/events/missing"))
                .andExpect(status().isNotFound());
    }

    private Event fixture(String id, String agentName, EventStatus status) {
        return Event.builder()
                .id(id)
                .agentId("a1")
                .agentName(agentName)
                .eventType("agent." + agentName)
                .triggerType(TriggerType.MANUAL)
                .triggeredBy("root")
                .status(status)
                .createdAt(Instant.now())
                .durationMs(5L)
                .build();
    }
}
