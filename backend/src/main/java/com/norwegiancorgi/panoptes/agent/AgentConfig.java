package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "agents")
public class AgentConfig {
    @Id
    private String id;

    @Indexed(unique = true)
    private String name;

    private String description;
    private String jarFile;
    private String className;
    private JsonNode parameters;
    private JsonNode inputSchema;
    private JsonNode outputSchema;
    private List<String> subscribesTo;
    private String schedule;
    private String createdBy;

    private Instant createdAt;

    private Instant updatedAt;
}
