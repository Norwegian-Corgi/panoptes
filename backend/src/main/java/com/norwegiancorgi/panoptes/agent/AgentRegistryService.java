package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SchemaLocation;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import com.norwegiancorgi.panoptes.agent.dto.AgentConfigRequest;
import com.norwegiancorgi.panoptes.agent.exception.AgentAlreadyExistsException;
import com.norwegiancorgi.panoptes.agent.exception.AgentNotFoundException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentConfigException;
import com.norwegiancorgi.panoptes.auth.CurrentUser;
import com.norwegiancorgi.panoptes.scheduling.AgentScheduler;
import org.quartz.CronExpression;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
public class AgentRegistryService {
    private static final String META_SCHEMA_URI = "https://json-schema.org/draft/2020-12/schema";

    private final AgentConfigRepository repository;
    private final AgentProperties properties;
    private final AgentScheduler scheduler;
    private final JsonSchemaFactory schemaFactory =
            JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
    private final JsonSchema metaSchema = schemaFactory.getSchema(SchemaLocation.of(META_SCHEMA_URI));

    public AgentRegistryService(AgentConfigRepository repository,
                                AgentProperties properties,
                                AgentScheduler scheduler) {
        this.repository = repository;
        this.properties = properties;
        this.scheduler = scheduler;
    }

    public List<AgentConfig> findAll() {
        return repository.findAll();
    }

    public AgentConfig findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new AgentNotFoundException(id));
    }

    public AgentConfig create(AgentConfigRequest request) {
        validateSchemas(request);
        validateJarExists(request.jarFile());
        validateSchedule(request.schedule());

        if (repository.existsByName(request.name())) {
            throw new AgentAlreadyExistsException(request.name());
        }

        Instant now = Instant.now();
        AgentConfig config = AgentConfig.builder()
                .name(request.name())
                .description(request.description())
                .jarFile(request.jarFile())
                .className(request.className())
                .parameters(request.parameters())
                .inputSchema(request.inputSchema())
                .outputSchema(request.outputSchema())
                .subscribesTo(request.subscribesTo())
                .schedule(request.schedule())
                .createdBy(CurrentUser.name())
                .createdAt(now)
                .updatedAt(now)
                .build();

        AgentConfig saved;
        try {
            saved = repository.save(config);
        } catch (DuplicateKeyException e) {
            throw new AgentAlreadyExistsException(request.name());
        }
        scheduler.schedule(saved);
        return saved;
    }

    public AgentConfig update(String id, AgentConfigRequest request) {
        AgentConfig existing = findById(id);
        validateSchemas(request);
        validateJarExists(request.jarFile());
        validateSchedule(request.schedule());

        if (!existing.getName().equals(request.name()) && repository.existsByName(request.name())) {
            throw new AgentAlreadyExistsException(request.name());
        }

        existing.setName(request.name());
        existing.setDescription(request.description());
        existing.setJarFile(request.jarFile());
        existing.setClassName(request.className());
        existing.setParameters(request.parameters());
        existing.setInputSchema(request.inputSchema());
        existing.setOutputSchema(request.outputSchema());
        existing.setSubscribesTo(request.subscribesTo());
        existing.setSchedule(request.schedule());
        existing.setUpdatedAt(Instant.now());

        AgentConfig saved;
        try {
            saved = repository.save(existing);
        } catch (DuplicateKeyException e) {
            throw new AgentAlreadyExistsException(request.name());
        }
        scheduler.reschedule(saved);
        return saved;
    }

    public void delete(String id) {
        if (!repository.existsById(id)) {
            throw new AgentNotFoundException(id);
        }
        scheduler.unschedule(id);
        repository.deleteById(id);
    }

    private void validateSchemas(AgentConfigRequest request) {
        validateSchema("inputSchema", request.inputSchema());
        validateSchema("outputSchema", request.outputSchema());
    }

    private void validateSchema(String field, JsonNode schema) {
        if (schema == null || !schema.isObject()) {
            throw new InvalidAgentConfigException(field + " must be a JSON object");
        }
        Set<ValidationMessage> errors;
        try {
            errors = metaSchema.validate(schema);
        } catch (Exception e) {
            throw new InvalidAgentConfigException(
                    field + " could not be validated as a JSON Schema: " + e.getMessage());
        }
        if (!errors.isEmpty()) {
            throw new InvalidAgentConfigException(
                    field + " is not a valid JSON Schema: " + errors);
        }
    }

    private void validateSchedule(String schedule) {
        if (schedule == null || schedule.isBlank()) {
            return;
        }
        if (!CronExpression.isValidExpression(schedule)) {
            throw new InvalidAgentConfigException(
                    "schedule is not a valid Quartz cron expression: " + schedule);
        }
    }

    private void validateJarExists(String jarFile) {
        Path base = Path.of(properties.jarDirectory()).toAbsolutePath().normalize();
        Path target = base.resolve(jarFile).normalize();
        if (!target.startsWith(base)) {
            throw new InvalidAgentConfigException("Invalid JAR file path: " + jarFile);
        }
        if (!Files.isRegularFile(target)) {
            throw new InvalidAgentConfigException(
                    "JAR file not found in agents directory: " + jarFile);
        }
    }
}
