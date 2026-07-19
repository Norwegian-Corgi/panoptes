package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import com.norwegiancorgi.panoptes.agent.exception.AgentClassLoadException;
import com.norwegiancorgi.panoptes.agent.exception.AgentExecutionException;
import com.norwegiancorgi.panoptes.agent.exception.AgentNotFoundException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentInputException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentOutputException;
import com.norwegiancorgi.panoptes.event.EventRecorder;
import com.norwegiancorgi.panoptes.event.TriggerType;
import com.norwegiancorgi.panoptes.sdk.Agent;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@Service
public class AgentExecutor {

    private final AgentConfigRepository repository;
    private final AgentProperties properties;
    private final EventRecorder recorder;
    private final JsonSchemaFactory schemaFactory =
            JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);

    public AgentExecutor(AgentConfigRepository repository,
                         AgentProperties properties,
                         EventRecorder recorder) {
        this.repository = repository;
        this.properties = properties;
        this.recorder = recorder;
    }

    public JsonNode execute(String agentId, JsonNode input, TriggerType triggerType) {
        AgentConfig config = repository.findById(agentId)
                .orElseThrow(() -> new AgentNotFoundException(agentId));

        long start = System.nanoTime();
        try {
            JsonNode payload = runWithValidation(config, input);
            long durationMs = (System.nanoTime() - start) / 1_000_000;
            recorder.recordSuccess(config, triggerType, input, payload, durationMs);
            return payload;
        } catch (RuntimeException e) {
            long durationMs = (System.nanoTime() - start) / 1_000_000;
            recorder.recordFailure(config, triggerType, input, e.getMessage(), durationMs);
            throw e;
        }
    }

    private JsonNode runWithValidation(AgentConfig config, JsonNode input) {
        validate(config.getInputSchema(), input, true, config.getName());
        Path jarPath = resolveJar(config);
        JsonNode output = invoke(config, jarPath, input);
        if (output == null) {
            throw new InvalidAgentOutputException(config.getName(), "agent returned null");
        }
        validate(config.getOutputSchema(), output, false, config.getName());
        return output;
    }

    private JsonNode invoke(AgentConfig config, Path jarPath, JsonNode input) {
        URL jarUrl;
        try {
            jarUrl = jarPath.toUri().toURL();
        } catch (Exception e) {
            throw new AgentClassLoadException(config.getName(),
                    "Invalid JAR path: " + jarPath, e);
        }

        try (URLClassLoader classLoader = new URLClassLoader(
                new URL[]{jarUrl},
                AgentExecutor.class.getClassLoader())) {

            Class<?> loadedClass;
            try {
                loadedClass = classLoader.loadClass(config.getClassName());
            } catch (ClassNotFoundException e) {
                throw new AgentClassLoadException(config.getName(),
                        "Class not found in JAR: " + config.getClassName(), e);
            }

            if (!Agent.class.isAssignableFrom(loadedClass)) {
                throw new AgentClassLoadException(config.getName(),
                        config.getClassName() + " does not implement "
                                + Agent.class.getName());
            }

            Agent agent;
            try {
                agent = (Agent) loadedClass.getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException e) {
                throw new AgentClassLoadException(config.getName(),
                        "Could not instantiate " + config.getClassName()
                                + " (needs a public no-arg constructor)", e);
            }

            AgentContext context = new DefaultAgentContext(config);

            try {
                return agent.execute(input, context);
            } catch (Exception e) {
                throw new AgentExecutionException(config.getName(), e);
            }
        } catch (IOException e) {
            throw new AgentClassLoadException(config.getName(),
                    "Failed to close JAR classloader", e);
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

    private Path resolveJar(AgentConfig config) {
        Path base = Path.of(properties.jarDirectory()).toAbsolutePath().normalize();
        Path target = base.resolve(config.getJarFile()).normalize();
        if (!target.startsWith(base)) {
            throw new AgentClassLoadException(config.getName(),
                    "Invalid JAR file path: " + config.getJarFile());
        }
        if (!Files.isRegularFile(target)) {
            throw new AgentClassLoadException(config.getName(),
                    "JAR file not found: " + config.getJarFile());
        }
        return target;
    }
}
