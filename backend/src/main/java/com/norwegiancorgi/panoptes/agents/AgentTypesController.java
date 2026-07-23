package com.norwegiancorgi.panoptes.agents;

import com.norwegiancorgi.panoptes.agents.dto.AgentTypeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/agent-types")
@Tag(name = "Agent Types", description = "Built-in agent types available for registration")
public class AgentTypesController {

    private final AgentTypeRegistry registry;

    public AgentTypesController(AgentTypeRegistry registry) {
        this.registry = registry;
    }

    @GetMapping
    @Operation(summary = "List all built-in agent types with their default schemas and parameters")
    public List<AgentTypeResponse> list() {
        return registry.list().stream()
                .map(AgentTypeResponse::from)
                .toList();
    }
}
