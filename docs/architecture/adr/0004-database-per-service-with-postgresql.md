---
status: accepted
date: 2026-12-14
decision-makers: Claude Code, on the owner's delegation (amendment A6)
---

# ADR-0004: Database per service with PostgreSQL

## Context and Problem Statement

Each service owns the data of its bounded context ([context map](../context-map.md)). Quality must not read the tables of Traceability: it keeps its own read model of lots, fed by events (master prompt §3.3). The master prompt asks for one database and one user per service (§4), on PostgreSQL with pgvector for Knowledge (§3.1). Keycloak needs a database too ([ADR-0007](0007-authentication-with-keycloak-oidc-and-pkce.md)). The stack runs on a laptop, so its resource use matters ([ADR-0019](0019-local-environment-with-docker-compose-profiles.md)).

How are the services' databases laid out, and how is their isolation enforced?

## Decision Drivers

- Each service owns its data: a change to one schema never breaks another service.
- The isolation is enforced by PostgreSQL, not only agreed on.
- Little memory and CPU on a laptop.
- Knowledge can use pgvector without superuser rights.
- Local development, Testcontainers and a later deployment use the same image.

## Considered Options

1. One PostgreSQL server, with one database and one user per service
2. One database, with one schema and one user per service
3. One PostgreSQL server per service
4. One database and one user, shared by every service

## Decision Outcome

Chosen option: **1**, because PostgreSQL enforces the isolation at the database level while one server keeps the local stack small.

- The server runs the `pgvector/pgvector` image with PostgreSQL 19 ([ADR-0002](0002-verified-versions-and-update-policy.md)).
- Four databases, each owned by its own login role:

  | Database | Owner | Used by |
  | --- | --- | --- |
  | `traceability_db` | `traceability` | Traceability |
  | `quality_db` | `quality` | Quality |
  | `knowledge_db` | `knowledge` | Knowledge, with the `vector` extension |
  | `keycloak_db` | `keycloak` | Keycloak |

- `REVOKE ALL ON DATABASE … FROM PUBLIC` leaves the connection right to the owner alone, so a service cannot even connect to another service's database.
- Each owner also owns the `public` schema of its database (PostgreSQL 15 and later give it to the database owner), so the service's own migrations, Flyway or Alembic, create its tables without superuser rights.
- pgvector is not a trusted extension, so the superuser creates it in `knowledge_db` once. Knowledge then uses it as an ordinary user.
- [`infra/postgres/init/01-create-databases.sh`](../../../infra/postgres/init/01-create-databases.sh) creates all of this. The image runs it once, when it initializes an empty data directory. The passwords come from `.env` ([ADR-0019](0019-local-environment-with-docker-compose-profiles.md)), and psql variables quote every name and password.
- The superuser serves the init script and the health check only. No service uses it.

### Consequences

- Good, because the isolation is checked by PostgreSQL on every connection: a cross-context query fails at once instead of slipping through a review.
- Good, because one server uses about 50 MiB in the local stack, against one server per service.
- Good, because a service can move to its own server later by changing only its connection URL and credentials.
- Bad, because the init script runs only on an empty data directory. A new database or a changed password needs `task reset`, which deletes the local data, or the same SQL run by hand. The runbook describes both.
- Bad, because the services share one server's memory, CPU and availability. That is acceptable for development; a production deployment would separate them or use a managed service.
- Neutral, because no query can join across contexts. That is the point: cross-context reads go through events and read models (§3.3).

### Confirmation

- Phase 1 checks the four databases and their owners, the access control list of each database, a refused connection from `quality` to `traceability_db`, and the `vector` extension used by `knowledge`. The phase 1 report lists the commands.
- From phase 2, each service connects with its own user, and its migrations run as that user.

## Pros and Cons of the Options

### One server, one database and one user per service

- Good, because PostgreSQL enforces the isolation with the CONNECT right, and each service has its own catalog, extensions and migration history.
- Good, because it is the layout that the master prompt describes.
- Bad, because the services share the server's resources and failures.

### One database, one schema and one user per service

- Good, because it is also cheap, and the grants can isolate the schemas.
- Bad, because every user can still connect to the shared database, and the isolation rests on grants that each migration must keep right.
- Bad, because extensions and migration tools are per database, so the services would share them.

### One server per service

- Good, because the isolation is complete, resources and failures included.
- Bad, because four PostgreSQL servers cost memory and startup time on a laptop, for an isolation that the project does not need locally.

### One shared database and user

- Good, because it is the simplest to set up.
- Bad, because nothing stops a service from reading or changing another's tables, which contradicts §3.3 and the database-per-service rule of §4.

## More Information

- [PostgreSQL: database privileges](https://www.postgresql.org/docs/current/ddl-priv.html), [the public schema](https://www.postgresql.org/docs/current/ddl-schemas.html#DDL-SCHEMAS-PUBLIC) and [pgvector](https://github.com/pgvector/pgvector).
- Revisit if a service needs a different PostgreSQL version or configuration from the others, or when the project gets a deployment target (phase 8).
