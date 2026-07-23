# Panoptes

> **Disclaimer.** This codebase was written end-to-end by Claude (Anthropic's LLM) under human direction — architecture, implementation, tests, and documentation. Evaluate it accordingly: no line here has been through a human code review, and long-term maintainability, subtle correctness, and edge-case handling all carry the usual caveats of AI-generated code. **Use at your own risk. No warranty, no guarantees, not production-tested.**

Lightweight, self-hosted, event-driven agent orchestration platform.

Agents are Java functions built against the Panoptes SDK, registered via JSON config, and wired together through an event bus. Config-first, no drag-and-drop.

See [`PROJECT_BRIEF.md`](./PROJECT_BRIEF.md) for the design and architectural decisions, and [`CHANGELOG.md`](./CHANGELOG.md) for what's shipped.

## Project structure

```
panoptes/
├── backend/            Spring Boot 3.x app (Java 21) + Dockerfile
├── frontend/           Vue 3 + TypeScript SPA (Vite) + Dockerfile + nginx.conf
├── sdk/                Panoptes SDK — the Agent contract implemented by built-in types
├── docker-compose.yml  Full stack: mongo + rabbit + backend + frontend
├── .env.example        Overridable env vars (credentials, JWT secret, CORS origins)
└── pom.xml             Maven reactor (builds sdk + backend)
```

## Quick start — Docker (recommended)

```bash
cp .env.example .env    # optional: edit credentials / JWT secret before starting
docker compose up -d
```

| Service       | URL                                    |
|---------------|----------------------------------------|
| Frontend UI   | http://localhost:8081                  |
| Backend API   | http://localhost:8080                  |
| Swagger UI    | http://localhost:8081/swagger-ui.html  |
| OpenAPI JSON  | http://localhost:8081/v3/api-docs      |
| RabbitMQ mgmt | http://localhost:15672 (guest/guest)   |

Default login: **`root` / `root`** (override via `PANOPTES_AUTH_USERNAME` / `PANOPTES_AUTH_PASSWORD` in `.env`).

Stop with `docker compose down`. Data survives in named volumes (`mongodb_data`, `rabbitmq_data`); use `docker compose down -v` to wipe.

## Quick start — local dev

Start only the infrastructure containers:

```bash
docker compose up -d mongodb rabbitmq
```

Run the backend from the repo root:

```bash
mvn -pl sdk install
mvn -pl backend spring-boot:run
```

Run the frontend (in another shell):

```bash
cd frontend
npm install
npm run dev
```

The Vite dev server (http://localhost:5173) proxies `/api`, `/v3/api-docs`, `/swagger-ui`, and `/actuator` to the backend on `:8080`, so the same code paths that hit nginx in production hit Vite in dev.

## Prerequisites

- Java 21 (backend)
- Maven 3.9+ (backend)
- Node 20+ (frontend)
- Docker + Docker Compose v2 (all deployment paths)

## Built-in agent types

| ID | Description |
|----|-------------|
| `hello` | Returns a greeting message |
| `http-get` | Makes an HTTP GET request and returns the response |
| `conditional-forward` | Evaluates a SpEL condition against the input; forwards the payload if true, skips emitting an event if false |
| `email` | Sends an email via SMTP; subject and body support `{{path}}` templating over the input |

When creating an agent in the UI, pick a type from the dropdown — the input schema, output schema, and default parameters auto-populate. See [`sdk/README.md`](./sdk/README.md) for the SDK contract and how to add a new built-in type.

## API docs

Swagger UI is served at `/swagger-ui.html`. All `/api/*` endpoints (except `POST /api/auth/login`) require a JWT bearer token — obtain one by logging in, then click **Authorize** in Swagger to attach it.
