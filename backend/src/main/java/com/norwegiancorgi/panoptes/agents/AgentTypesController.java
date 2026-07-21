package com.norwegiancorgi.panoptes.agents;

import com.norwegiancorgi.panoptes.agents.dto.AgentTypeResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/agent-types")
public class AgentTypesController {

    private final AgentTypeRegistry registry;

    public AgentTypesController(AgentTypeRegistry registry) {
        this.registry = registry;
    }

    @GetMapping
    public List<AgentTypeResponse> list() {
        return registry.list().stream()
                .map(AgentTypeResponse::from)
                .toList();
    }
}
