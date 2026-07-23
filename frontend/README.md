# Panoptes Frontend

Vue 3 + TypeScript SPA (Vite) that talks to the Panoptes backend.

## Dev server

```bash
npm install
npm run dev
```

Serves on http://localhost:5173. `vite.config.ts` proxies `/api`, `/v3/api-docs`, `/swagger-ui`, and `/actuator` to `http://localhost:8080`, so run the backend separately (`mvn -pl backend spring-boot:run` from the repo root, or `docker compose up -d mongodb rabbitmq backend`).

`src/api/http.ts` uses an empty axios baseURL, so the same code path works in dev (Vite proxy) and in production (nginx proxy).

## Type-check and build

```bash
npm run build   # runs vue-tsc, then vite build; outputs to dist/
```

## Production

The frontend ships as a Docker image (`frontend/Dockerfile`): multi-stage build that produces the static bundle and serves it from `nginx:alpine`. The nginx config (`nginx.conf`) reverse-proxies backend routes to `http://backend:8080` inside the Compose network. See the root [`README.md`](../README.md) for the full stack quick-start.
