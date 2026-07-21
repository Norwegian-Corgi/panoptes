# Panoptes

Lightweight, self-hosted, event-driven agent orchestration platform.

Agents are Java functions built against the Panoptes SDK, registered via JSON config, and wired together through an event bus. Config-first, no drag-and-drop.

See [`PROJECT_BRIEF.md`](./PROJECT_BRIEF.md) for the full design and architectural decisions.

## Project structure

```
panoptes/
├── backend/          Spring Boot 3.x app (Java 21)
├── frontend/         Vue 3 + TypeScript SPA (Vite)
├── sdk/              Panoptes SDK — the Agent contract + reference examples
├── docker-compose.yml  MongoDB + RabbitMQ for local dev
└── pom.xml           Maven reactor (builds sdk + backend)
```

## Prerequisites

- Java 21
- Maven 3.9+
- Node 20+ (developed against Node 25)
- Docker (for MongoDB and RabbitMQ)

## Quick start

Start the infrastructure services:

```bash
docker compose up -d
```

Build and run the backend (from the repo root):

```bash
mvn -pl sdk install
mvn -pl backend spring-boot:run
```

The backend serves at http://localhost:8080. Health check: http://localhost:8080/actuator/health.

Run the frontend:

```bash
cd frontend
npm install
npm run dev
```

The frontend serves at http://localhost:5173.

## Using agents

Built-in agent types (Hello, HTTP GET) are bundled in the backend. When creating an agent in the UI, select a type from the dropdown — the platform handles instantiation and execution with no JAR files or classnames required.

To add a new built-in type, see `CHANGELOG.md`.
