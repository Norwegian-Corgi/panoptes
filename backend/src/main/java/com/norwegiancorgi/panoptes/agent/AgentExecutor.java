package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import com.norwegiancorgi.panoptes.agent.exception.AgentExecutionException;
import com.norwegiancorgi.panoptes.agent.exception.AgentNotFoundException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentInputException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentOutputException;
import com.norwegiancorgi.panoptes.agents.AgentTypeRegistry;
import com.norwegiancorgi.panoptes.event.EventRecorder;
import com.norwegiancorgi.panoptes.event.TriggerType;
import com.norwegiancorgi.panoptes.sdk.Agent;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class AgentExecutor {

    private final AgentConfigRepository repository;
    private final AgentTypeRegistry agentTypeRegistry;
    private final EventRecorder recorder;
    private final JsonSchemaFactory schemaFactory =
            JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);

    public AgentExecutor(AgentConfigRepository repository,
                         AgentTypeRegistry agentTypeRegistry,
                         EventRecorder recorder) {
        this.repository = repository;
        this.agentTypeRegistry = agentTypeRegistry;
        this.recorder = recorder;
    }

    public JsonNode execute(String agentId, JsonNode input, TriggerType triggerType) {
        AgentConfig config = repository.findById(agentId)
                .orElseThrow(() -> new AgentNotFoundException(agentId));

        long start = System.nanoTime();
        try {
            JsonNode payload = runWithValidation(config, input);
            long durationMs = (System.nanoTime() - start) / 1_000_000;
            if (payload == null) {
                recorder.recordSkipped(config, triggerType, input, durationMs);
            } else {
                recorder.recordSuccess(config, triggerType, input, payload, durationMs);
            }
            return payload;
        } catch (RuntimeException e) {
            long durationMs = (System.nanoTime() - start) / 1_000_000;
            recorder.recordFailure(config, triggerType, input, e.getMessage(), durationMs);
            throw e;
        }
    }

    private JsonNode runWithValidation(AgentConfig config, JsonNode input) {
        validate(config.getInputSchema(), input, true, config.getName());
        JsonNode output = invoke(config, input);
        if (output == null) {
            return null;
        }
        validate(config.getOutputSchema(), output, false, config.getName());
        return output;
    }

    private JsonNode invoke(AgentConfig config, JsonNode input) {
        Agent agent = agentTypeRegistry.instantiate(config.getAgentType());
        AgentContext context = new DefaultAgentContext(config);
        try {
            return agent.execute(input, context);
        } catch (Exception e) {
            throw new AgentExecutionException(config.getName(), e);
        }
    }

    private void validate(JsonNode schema, JsonNode payload, boolean isInput, String agentName) {
        JsonSchema jsonSchema = schemaFactory.getSchema(schema);
        Set<ValidationMessage> errors = jsonSchema.validate(payload);
        if (errors.isEmpty()) {
            return;
        }
        if (isInput) {
            throw new InvalidAgentInputException(agentName, errors);
        }
        throw new InvalidAgentOutputException(agentName, errors);
    }
}
