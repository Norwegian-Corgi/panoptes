package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.norwegiancorgi.panoptes.agent.dto.AgentConfigRequest;
import com.norwegiancorgi.panoptes.agent.dto.AgentConfigResponse;
import com.norwegiancorgi.panoptes.event.TriggerType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/agents")
@Tag(name = "Agents", description = "Register, configure, and manually invoke agents")
public class AgentRegistryController {

    private final AgentRegistryService service;
    private final AgentExecutor executor;

    public AgentRegistryController(AgentRegistryService service, AgentExecutor executor) {
        this.service = service;
        this.executor = executor;
    }

    @GetMapping
    @Operation(summary = "List all registered agents")
    public List<AgentConfigResponse> list() {
        return service.findAll().stream()
                .map(AgentConfigResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch a single agent by id")
    public AgentConfigResponse get(@PathVariable String id) {
        return AgentConfigResponse.from(service.findById(id));
    }

    @PostMapping
    @Operation(summary = "Register a new agent")
    public ResponseEntity<AgentConfigResponse> create(@Valid @RequestBody AgentConfigRequest request) {
        AgentConfig created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(AgentConfigResponse.from(created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing agent's configuration")
    public AgentConfigResponse update(@PathVariable String id,
                                      @Valid @RequestBody AgentConfigRequest request) {
        return AgentConfigResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an agent")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/trigger")
    @Operation(summary = "Manually invoke an agent",
            description = "Runs the agent with the given input payload and returns its output "
                    + "(or an empty body if the agent chose to skip event emission).")
    public JsonNode trigger(@PathVariable String id, @RequestBody JsonNode input) {
        return executor.execute(id, input, TriggerType.MANUAL);
    }
}
