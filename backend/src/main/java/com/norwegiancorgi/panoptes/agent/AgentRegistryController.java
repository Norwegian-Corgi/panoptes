package com.norwegiancorgi.panoptes.agent;

import com.norwegiancorgi.panoptes.agent.dto.AgentConfigRequest;
import com.norwegiancorgi.panoptes.agent.dto.AgentConfigResponse;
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
public class AgentRegistryController {

    private final AgentRegistryService service;

    public AgentRegistryController(AgentRegistryService service) {
        this.service = service;
    }

    @GetMapping
    public List<AgentConfigResponse> list() {
        return service.findAll().stream()
                .map(AgentConfigResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public AgentConfigResponse get(@PathVariable String id) {
        return AgentConfigResponse.from(service.findById(id));
    }

    @PostMapping
    public ResponseEntity<AgentConfigResponse> create(@Valid @RequestBody AgentConfigRequest request) {
        AgentConfig created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(AgentConfigResponse.from(created));
    }

    @PutMapping("/{id}")
    public AgentConfigResponse update(@PathVariable String id,
                                      @Valid @RequestBody AgentConfigRequest request) {
        return AgentConfigResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
