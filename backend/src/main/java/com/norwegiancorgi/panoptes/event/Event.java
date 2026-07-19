package com.norwegiancorgi.panoptes.event;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "events")
public class Event {
    @Id
    private String id;

    @Indexed
    private String agentId;

    @Indexed
    private String agentName;

    @Indexed
    private String eventType;

    private TriggerType triggerType;
    private String triggeredBy;

    private JsonNode input;

    private EventStatus status;

    private JsonNode payload;
    private String errorMessage;

    private Long durationMs;

    @Indexed
    private Instant createdAt;
}
