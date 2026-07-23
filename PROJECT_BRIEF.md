# Panoptes — Project Brief

## Overview

Panoptes is a lightweight, self-hosted agent orchestration platform for both technical and non-technical users. Agents are discrete Java functions built against a platform SDK, registered via JSON config (defining inputs, outputs, and parameters), and wired together through an event bus. The platform is intentionally config-driven — no visual canvas — and designed to run on minimal resources via Docker.

---

## Tech Stack

| Layer | Choice | Reason |
|---|---|---|
| Backend | Java + Spring Boot | Matches agent SDK language, strong ecosystem for scheduling and messaging |
| Event Bus | RabbitMQ | Lightweight, natural fit for event routing between agents, first-class Spring AMQP support |
| Database | MongoDB | Schema-flexible — ideal for storing heterogeneous agent configs and event payloads |
| Frontend | TypeScript + Vue 3 | Modern, lightweight SPA with strong TypeScript support |
| Auth | JWT (Spring Security) | Simple single-user auth for MVP, clean path to multi-user/tenant later |
| Deploy | Docker Compose | Self-hosted, minimal infrastructure, all services bundled |

---

## MVP Feature List (build order)

1. **Agent registration** — register agents via JSON config (name, input schema, output schema, parameters, `agentType` id)
2. **Java SDK** — small library defining the `Agent` contract that all built-in agent types implement
3. **Manual trigger** — trigger any agent via UI or REST API for development and testing
4. **Event persistence** — every event emitted by an agent is stored in MongoDB with full payload and metadata
5. **Agent chaining** — agents subscribe to event types; when a matching event is emitted, the subscribed agent is invoked
6. **Scheduling** — agents can be configured with a cron expression in their JSON config to run on a schedule

---

## Out of Scope (v1)

- Drag-and-drop visual canvas
- Multi-tenancy and role-based access control
- Agent versioning and rollback
- Heavy/rich UI (dashboards, analytics)
- Agent marketplace or sharing

---

## Suggested Architecture

**REST API (Spring Boot)** handles agent registration, manual triggers, and event history queries. **RabbitMQ** acts as the event bus — agents emit events as messages, and the platform routes them to subscribed agents based on event type. **MongoDB** stores agent configs, scheduled jobs, and the full event log. **Quartz Scheduler** (embedded in Spring Boot) handles cron-based agent execution. The **Java SDK** defines the `Agent` interface that every agent type implements; built-in types live in the backend and are picked up automatically at boot. The **Vue 3 SPA** provides a minimal UI for config management, manual triggering, and event log inspection.

---

## Agent Delivery

**MVP:** Built-in agent types compiled into the backend. Each type is a class implementing `com.norwegiancorgi.panoptes.sdk.Agent` under `backend/.../agents/builtin/`, with an inner `@Component` implementing `AgentTypeProvider` that advertises its id, display name, default schemas, and default parameters. Spring's component scan discovers them at boot; the UI's type dropdown is populated from `GET /api/agent-types`. Adding a new type is a code change + rebuild — no filesystem drop-directory, no reflective loading.

**Post-MVP:** External agent submission (either JAR upload or a git-pull-and-compile flow) once multi-user arrives and untrusted agent code becomes a concern. This will land alongside the process-level sandboxing described below — bringing arbitrary user code into the platform JVM is only safe under real isolation.

---

## Sandboxing

**MVP:** None. All agents run inside the platform JVM's own classloader. Safe because agents are code the operator wrote and compiled themselves — the operator and the agent author are the same person, and the deployment is single-user and self-hosted.

**Post-MVP (when multi-user or externally-submitted agents arrive):** Separate JVM process per agent, with a pre-warmed worker pool to avoid startup latency. Provides real isolation against crashes, memory leaks, `System.exit()`, and reflection escapes. Resource limits enforced via JVM flags.

**Design constraint that keeps the migration cheap:** The SDK contract is **JSON-in / JSON-out** from day one. Agents receive a serializable input payload and return a serializable output payload (or `null` to signal "no event to emit") — no rich in-process Java objects, callbacks, or streams across the agent boundary. This aligns naturally with the RabbitMQ event format and means switching from in-process invocation to a subprocess or container per agent is a swap of the invocation layer, not a breaking SDK change.

---

## Event Schema Enforcement

Agent input and output schemas in the JSON config are **JSON Schema** documents, and the platform validates payloads at both boundaries at runtime:

- **Input validation** — before invoking the agent, the incoming event payload is validated against the agent's declared input schema. Invalid input → agent is not invoked, an error event is published.
- **Output validation** — before publishing the agent's return value as an event, it is validated against the declared output schema. Invalid output → the event is discarded, an error event is published.

Validation is implemented using a mature Java library (e.g. `networknt/json-schema-validator`). Schemas double as UI hints: the manual trigger form can be auto-generated from the input schema, and schema-aware chaining suggestions become possible in the UI.

---

## Auth

**MVP:** Static credentials via environment variables in `docker-compose.yml`. Spring Security validates username/password on `/login` and issues a locally-signed JWT. No user store, no setup flow, no user management UI.

**Post-MVP (multi-tenancy):** Keycloak as external IAM. Platform switches to `spring-boot-starter-oauth2-resource-server` and validates JWTs against Keycloak's JWKS endpoint. Keycloak owns login flows, password resets, MFA, and user management.

**Design constraint that keeps the migration trivial:** Wherever platform data is associated with a user (agent ownership, audit trail, event provenance), reference the user via an abstract **subject ID string** — never a foreign key to a local `users` collection. In the MVP the subject ID is the configured username (or literal `"root"`); post-migration it becomes the `sub` claim from the Keycloak JWT. Same field, different source, zero data migration when Keycloak arrives.

---

## Open Questions / Risks

All architectural questions in scope for 0.1.0 are resolved and shipped:

- **Docker Compose layout** — full stack (mongo + rabbit + backend + frontend) with healthchecks and ordered startup; env vars documented in `.env.example`
- **Agent SDK API surface** — `Agent.execute(JsonNode input, AgentContext context)`; context exposes agent name, static parameters, and a scoped logger; `null` return skips event emission
- **RabbitMQ topology** — implemented in `com.norwegiancorgi.panoptes.config.RabbitConfig` and consumed by `EventDispatcher`

Open items deferred to the multi-tenant phase:

- **Process-level sandboxing** — required before accepting externally-submitted agent code
- **Keycloak integration** — the subject-ID pattern above is the migration hook; wiring is a `spring-boot-starter-oauth2-resource-server` swap
- **Externally-submitted agents** — JAR upload or git-pull-and-compile flow, gated on sandboxing landing first
