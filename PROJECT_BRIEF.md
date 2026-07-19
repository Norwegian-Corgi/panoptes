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

1. **Agent registration** — register agents via JSON config (name, input schema, output schema, parameters, JAR reference)
2. **Java SDK** — Maven library agents implement to define their logic and interact with the platform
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

**REST API (Spring Boot)** handles agent registration, manual triggers, and event history queries. **RabbitMQ** acts as the event bus — agents emit events as messages, and the platform routes them to subscribed agents based on event type. **MongoDB** stores agent configs, scheduled jobs, and the full event log. **Quartz Scheduler** (embedded in Spring Boot) handles cron-based agent execution. The **Java SDK** is a separate Maven artifact — developers implement an interface, build a JAR, and point the JSON config at it. The platform loads the JAR, runs the agent in a sandboxed ClassLoader with network egress permitted, and publishes the result as an event. **Vue 3 SPA** provides a minimal UI for config management, manual triggering, and event log inspection.

---

## JAR Delivery

**MVP:** Local path via Docker volume. Developer builds the JAR and places it in a host directory (e.g. `./agents/`). Docker Compose mounts that directory into the platform container. The agent JSON config references the JAR by filename.

**Post-MVP:** REST API upload (`POST /agents/{id}/jar`). Platform accepts a multipart upload and stores the JAR on an internal mounted volume. Unblocks remote self-hosted deployments and CI/CD workflows.

**Deferred:** Maven repository reference (requires running Nexus/Artifactory — too heavy for MVP).

---

## Sandboxing

**MVP:** ClassLoader isolation. Each agent JAR is loaded into its own `URLClassLoader` inside the platform JVM. Agents cannot see the platform's classes or other agents' classes. Suitable because the MVP is single-user and self-hosted — the agent author and platform operator are the same person, so agents are trusted code.

**Post-MVP (when multi-user is introduced):** Separate JVM process per agent, with a pre-warmed worker pool to avoid startup latency. Provides real isolation against crashes, memory leaks, `System.exit()`, and reflection escapes. Resource limits enforced via JVM flags.

**Design constraint that keeps the migration cheap:** The SDK contract must be **JSON-in / JSON-out** from day one. Agents receive a serializable input payload and return a serializable output payload — no rich in-process Java objects, callbacks, or streams across the agent boundary. This aligns naturally with the RabbitMQ event format and means switching from ClassLoader isolation to process isolation is a swap of the invocation layer, not a breaking SDK change.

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

All major architectural questions are resolved. Remaining items to firm up during implementation:

- **Docker Compose layout** — service topology, volume mounts for agent JARs and MongoDB data, and environment variable conventions
- **Agent SDK API surface** — the exact interface method(s) agents implement, and what utilities the platform exposes to agents (logging, event emission, context)
- **RabbitMQ topology** — exchange/queue naming, routing key conventions for event-type-based subscription
