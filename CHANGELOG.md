# Changelog

## [0.1.0] - 2026-07-23

First tagged release. MVP scope from `PROJECT_BRIEF.md` is complete: agent registration, JSON-in/JSON-out SDK, manual triggers, event persistence, agent chaining via RabbitMQ, and cron scheduling. Auth (JWT), a Vue 3 UI, Swagger docs, and a Docker Compose deployment ship in the same release.

### Backend

- **Agent runtime.** `AgentExecutor` runs each invocation with strict JSON Schema validation on both input and output (`networknt/json-schema-validator`), records the outcome as an `Event`, and publishes successful events to RabbitMQ for downstream chaining.
- **Bundled agent types.** Agents live in `backend/.../agents/builtin/` and are discovered automatically via Spring component scan — each type declares itself with an inner `@Component` implementing `AgentTypeProvider`. External JAR loading (`URLClassLoader`, `agents/` drop-directory) was removed in favor of this bundled model; `AgentConfig` references a type by string id (`agentType`) rather than JAR filename + class name.
- **Skip semantics.** An agent returning `null` from `execute` records a `SKIPPED` event, bypasses output-schema validation, and does not notify chained subscribers. Used by `conditional-forward` for filter-style behavior.
- **Auth.** Static-credential login (`POST /api/auth/login`) issues an HS384 JWT. All `/api/*` endpoints except login require a bearer token. Credentials and JWT secret come from env vars for a clean swap to Keycloak later.
- **Subject-ID pattern.** Every user-associated field (`createdBy`, `triggeredBy`) holds an abstract subject string sourced from the security context, never a foreign key — the same field becomes the Keycloak `sub` claim under multi-tenancy with zero data migration.
- **Cron scheduling** via Quartz (in-memory job store); manual triggers via `POST /api/agents/{id}/trigger`.
- **Swagger / OpenAPI docs** served at `/swagger-ui.html` (JSON at `/v3/api-docs`), with a global bearer-JWT security scheme so "Authorize" in the UI covers every protected endpoint.

### Frontend

- Vue 3 + TypeScript SPA (Vite): agent registration form with a type dropdown that auto-fills schemas and parameters, event list + detail views, login, and a status badge that reflects `SUCCESS` / `FAILED` / `SKIPPED`.
- axios uses same-origin relative URLs so the identical build works behind nginx in Docker and behind the Vite dev proxy locally.

### Built-in agent types

| ID | Display name | Description |
|----|-------------|-------------|
| `hello` | Hello | Returns a greeting message |
| `http-get` | HTTP GET | Makes an HTTP GET request and returns the response |
| `conditional-forward` | Conditional Forward | Evaluates a SpEL condition against the input; forwards the payload if true, skips emission if false |
| `email` | Email (SMTP) | Sends an email via SMTP; subject and body support `{{path}}` placeholders that reference input fields |

### Deployment

- `docker-compose.yml` runs the whole stack (MongoDB, RabbitMQ, backend, frontend) with healthchecks and ordered startup via `depends_on: service_healthy`.
- Backend and frontend ship as multi-stage Docker images (Maven → JRE 21; Node → nginx:alpine). The frontend's nginx reverse-proxies `/api`, `/v3/api-docs`, `/swagger-ui`, and `/actuator` to `backend:8080` so the browser talks same-origin.
- All overridable settings (credentials, JWT secret, CORS origins, RabbitMQ auth) are documented in `.env.example`.

### Testing

145 backend tests pass; 2 Testcontainers integration tests are skipped when Docker is unavailable. `EmailAgentTest` uses GreenMail for real end-to-end SMTP delivery.

### Adding a new built-in agent type

1. Write a class implementing `com.norwegiancorgi.panoptes.sdk.Agent` in `backend/src/main/java/com/norwegiancorgi/panoptes/agents/builtin/`.
2. Add an inner `static @Component` class implementing `AgentTypeProvider` that returns an `AgentTypeDefinition` (id, display name, description, class reference, default input/output schemas, default parameters).
3. Write unit tests alongside it.
4. Rebuild and redeploy. The type appears in `GET /api/agent-types` and the "New agent" dropdown automatically.

See `sdk/README.md` for the SDK contract, and any of the existing types in `agents/builtin/` for a working reference.

### Out of scope for 0.1.0

- Drag-and-drop visual canvas
- Multi-tenancy / RBAC (Keycloak integration is planned; the subject-ID pattern above is the migration hook)
- Agent versioning / rollback
- Dashboards, analytics, agent marketplace
- Process-level sandboxing (MVP runs all agents in the platform JVM's classloader)
