# Architecture

## Implemented Week 1

A Java-first modular monolith: Java 21, Spring Boot 4.1.3, MVC/Validation, Data JPA for canonical reads, JDBC for PostgreSQL atomic inserts, Flyway, Jackson, RestClient, Caffeine, Actuator and Springdoc 3.2.1. React 19, strict TypeScript, Vite 8, React Router and TanStack Query render the website.

```mermaid
flowchart LR
  Browser[React website] -->|same-origin /api| API[Spring MVC]
  API --> Search[Search and provider adapter]
  Search --> Cache[Bounded Caffeine caches]
  Search -->|approved HTTPS only| OL[Open Library]
  API --> Catalog[Catalog and evidence]
  Catalog -->|JPA reads / atomic JDBC writes| PG[(PostgreSQL 17)]
```

Feature packages are catalog, search, integrations, evidence, configuration, shared and operations. Each contains active Week 1 behavior. Resolution first fetches bounded metadata, then invokes a separate transactional store. `ON CONFLICT DO NOTHING`, exact external IDs, per-work row locking and uniqueness handle competing inserts. Work, edition and contributor identities remain distinct. Sources retain immutable factual snapshots.

Local topology is one PostgreSQL container plus host Java and Vite processes. PostgreSQL uses 384 MiB; Java uses 384 MiB heap in scripts; Hikari has five connections and Tomcat has at most 24 request threads. No additional service is needed. Dependencies and browser downloads consume disk on first run.

Production target (not deployed): static frontend and API behind a single HTTPS origin, `/api` reverse proxy and SPA history fallback. No CORS is enabled. Bind and forwarding trust must be explicitly reviewed for any future container/reverse proxy deployment. Restrict network egress at the deployment boundary to the provider and required infrastructure; the current application also validates the provider origin and redirect paths.

## Planned, not implemented

Week 2 introduces PostgreSQL durable research jobs, report persistence and claim-level evidence. Optional free-tier AI consumes curated evidence; factual metadata remains deterministic. No Redis, queue broker, vector database, Python service, microservice or paid fallback is planned for this milestone.
