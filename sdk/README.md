# Panoptes SDK

The Java library agents implement to plug logic into the Panoptes platform.

An agent is a class that implements a single interface. The platform calls the agent's `execute` method with a JSON input (validated against the agent's declared input schema) and publishes the returned JSON as an event (validated against the output schema).

## Where agents live

Built-in agent types are compiled into the backend and discovered at boot via Spring component scan. Each type ships with:

- an `Agent` implementation (the logic)
- an inner `@Component` class implementing `AgentTypeProvider` (advertises the type id, display name, default schemas, and default parameters)

Look under `backend/src/main/java/com/norwegiancorgi/panoptes/agents/builtin/` for the current types (`hello`, `http-get`, `conditional-forward`, `email`).

External JAR loading is **not** supported. If you need a new agent, add it to the backend module — see [Adding a new built-in type](#adding-a-new-built-in-type) below.

## The interfaces

```java
public interface Agent {
    JsonNode execute(JsonNode input, AgentContext context) throws Exception;
}

public interface AgentContext {
    String getAgentName();
    JsonNode getParameters();
    Logger getLogger();
}
```

## Contract

- **JSON-in / JSON-out.** Inputs and outputs are `JsonNode`. No custom Java types cross the platform boundary — this keeps the future move from ClassLoader-isolated agents to process-isolated agents a swap of the invocation layer, not a breaking SDK change.
- **Schemas are enforced.** The platform validates `input` against the registered input schema before calling `execute`, and validates the return value against the output schema before publishing. Throwing an exception prevents any event from being published.
- **`null` skips the event.** Returning `null` records a `SKIPPED` invocation and does not notify chained subscribers. Use this for filter-style agents (e.g. `conditional-forward`).
- **Parameters, not runtime state.** `context.getParameters()` returns the JSON block declared at registration time — treat it as configuration, not per-invocation input.
- **Log through the context.** Use `context.getLogger()` rather than creating your own SLF4J logger. Entries land in the platform log stream tagged with the agent's identity.

## Adding a new built-in type

1. Create a class implementing `Agent` under `backend/src/main/java/com/norwegiancorgi/panoptes/agents/builtin/`.
2. Add an inner static `@Component` class implementing `AgentTypeProvider` that returns an `AgentTypeDefinition` (id, display name, description, class reference, default input/output schemas, default parameters).
3. Write unit tests alongside it under `backend/src/test/java/...`.
4. Rebuild and redeploy the backend. The new type shows up in `GET /api/agent-types` and the "New agent" dropdown automatically.

See any of the existing types in `agents/builtin/` for a working reference.
