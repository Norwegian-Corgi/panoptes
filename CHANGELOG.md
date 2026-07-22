# Changelog

## [Unreleased]

### Bundled agent types + dropdown UI (replaces JAR-based loading)

**Motivation:** The previous model required users to write Java code, build a JAR with Maven, copy it into an `agents/` directory, and then type the exact filename and fully-qualified class name into a form. This was inaccessible to non-Java users and a security risk — anyone with filesystem access could drop a malicious JAR into the agents directory and have it executed by the platform.

**What changed:**

- **Removed external JAR loading.** `AgentExecutor` no longer uses `URLClassLoader` to load agent code from the filesystem. Agent implementations are now compiled as part of the backend Maven build and loaded from the application's own classloader.

- **Introduced `AgentTypeRegistry`.** A new Spring service (`com.norwegiancorgi.panoptes.agents.AgentTypeRegistry`) maintains a registry of built-in agent types. Each type is described by an `AgentTypeDefinition` record (id, display name, description, class reference, and default schemas). Instantiation uses a plain `newInstance()` call — no classloader tricks.

- **New `GET /api/agent-types` endpoint.** Returns the list of available agent types with their metadata and default schemas. Used by the frontend to populate the dropdown.

- **Replaced `jarFile`/`className` with `agentType` across the stack.** The `AgentConfig` MongoDB document, request/response DTOs, and all frontend types now use a single `agentType` string identifier (e.g. `"http-get"`) instead of a JAR filename and a fully-qualified class name.

- **Dropdown in the UI.** The "New agent" form now shows a `<select>` populated from `/api/agent-types`. Selecting a type auto-fills the input schema, output schema, and default parameters. Existing agents (edit mode) keep their current schemas.

- **Removed `AgentProperties` and the `agents/` directory.** The `panoptes.agents.jar-directory` config key and the `agents/` folder of pre-built JARs are no longer used.

**Built-in agent types (as of this change):**

| ID | Display name | Description |
|----|-------------|-------------|
| `hello` | Hello | Returns a greeting message |
| `http-get` | HTTP GET | Makes an HTTP GET request and returns the response |
| `conditional-forward` | Conditional Forward | Evaluates a SpEL condition against the input payload and forwards it if true |

**Adding a new built-in type:**

1. Write a class implementing `com.norwegiancorgi.panoptes.sdk.Agent` in `backend/src/main/java/com/norwegiancorgi/panoptes/agents/builtin/`.
2. Register it in `AgentTypeRegistry` by calling `register(...)` with the type id, display name, description, class reference, and default schemas.
3. Rebuild and redeploy the backend.

The `sdk/examples/` directory remains in the repo as reference implementations showing how agents are structured.
