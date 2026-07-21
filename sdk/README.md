# Panoptes SDK

The Java library agent developers implement to plug logic into the Panoptes platform.

An agent is a class that implements a single interface, packaged as a JAR, and registered with the platform via a JSON config. Panoptes loads the JAR on demand, calls the agent's `execute` method with a validated JSON input, and publishes the returned JSON as an event.

## Add the dependency

The SDK isn't yet published to a public Maven repo. For now, build and install it locally from the monorepo:

```bash
mvn -pl sdk install
```

Then depend on it from your agent project:

```xml
<dependency>
    <groupId>com.norwegiancorgi.panoptes</groupId>
    <artifactId>panoptes-sdk</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Write an agent

Implement the `Agent` interface:

```java
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.norwegiancorgi.panoptes.sdk.Agent;
import com.norwegiancorgi.panoptes.sdk.AgentContext;

public class HelloAgent implements Agent {

    @Override
    public JsonNode execute(JsonNode input, AgentContext context) {
        String name = input.path("name").asText("world");
        context.getLogger().info("greeting {}", name);

        ObjectNode out = JsonNodeFactory.instance.objectNode();
        out.put("greeting", "hello, " + name);
        return out;
    }
}
```

## The contract

- **JSON-in / JSON-out.** Inputs and outputs are `JsonNode`. No custom Java types cross the platform boundary. This constraint keeps the platform's future move from ClassLoader-isolated agents to process-isolated agents a swap of the invocation layer, not a breaking SDK change.
- **Schemas are enforced.** The platform validates `input` against your registered input schema before calling `execute`, and validates the return value against your output schema before publishing. Throwing an exception prevents any event from being published.
- **Parameters, not runtime state.** `context.getParameters()` returns the JSON block declared at registration time — treat it as configuration, not per-invocation input.
- **Log through the context.** Use `context.getLogger()` rather than creating your own SLF4J logger. Entries land in the platform log stream tagged with the agent's identity.

## Package and deploy

Build your agent to a JAR (any standard Maven / Gradle setup works — no plugin required). Drop the resulting JAR into the platform's configured agents directory (`./agents/` by default; mounted into the container via Docker Compose). Register the agent with the platform by `POST`ing its config to `/api/agents`, referencing the JAR filename and the fully-qualified class name.

### Publishing the bundled example agents

The reference agents under `sdk/examples/` (`hello`, `http-get`) can be built and copied into `./agents/` in one shot:

```bash
sdk/publish-agents.sh              # build every example, then copy
sdk/publish-agents.sh --no-build   # just copy what's already in target/
```

Each JAR is named after its module directory (e.g. `sdk/examples/hello/target/*.jar` → `agents/hello.jar`) so `AgentConfig.jarFile` values stay stable across version bumps.

See the top-level [`README.md`](../README.md) for platform setup and [`PROJECT_BRIEF.md`](../PROJECT_BRIEF.md) for the design decisions behind these choices.
