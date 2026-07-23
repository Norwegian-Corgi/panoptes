package com.norwegiancorgi.panoptes.event;

import com.norwegiancorgi.panoptes.event.dto.EventResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/events")
@Tag(name = "Events", description = "Query recorded agent invocation events")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List recent events",
            description = "Optionally filter by agent id, status (SUCCESS/FAILED/SKIPPED), and a lower time bound.")
    public List<EventResponse> list(
            @RequestParam(required = false) String agentId,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,
            @RequestParam(required = false, defaultValue = "100") int limit) {
        return service.findEvents(agentId, status, since, limit).stream()
                .map(EventResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch a single event by id")
    public EventResponse get(@PathVariable String id) {
        return EventResponse.from(service.findById(id));
    }
}
