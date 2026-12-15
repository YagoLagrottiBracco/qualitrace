---
status: accepted
date: 2026-12-14
decision-makers: Claude Code, on the owner's delegation (amendment A6)
---

# ADR-0008: API gateway with Spring Cloud Gateway Server Web MVC

## Context and Problem Statement

The Angular app reaches three backend services through one API gateway built with Spring Cloud Gateway (master prompt §3.1). In phase 5 the gateway validates JWTs, restricts CORS, adds security headers and applies a basic rate limit (§3.6). Spring Cloud Gateway has two server flavors: one on Spring WebFlux, which is reactive and runs on Netty, and one on Spring Web MVC, which runs on the servlet stack. The phase 1 skeleton has to pick one, and the choice gets costly to reverse once routes and filters exist.

Which flavor of Spring Cloud Gateway does QualiTrace use?

## Decision Drivers

- One programming model across the JVM services, which use Spring Web MVC with virtual threads (§4).
- Support, in phase 5, for JWT validation, CORS, security headers and rate limiting.
- The simplest option to read, test and debug.
- A Spring Cloud release train that supports Spring Boot 4.2 ([ADR-0002](0002-verified-versions-and-update-policy.md)).

## Considered Options

1. Spring Cloud Gateway Server Web MVC
2. Spring Cloud Gateway Server WebFlux
3. A plain Spring Web MVC application with Spring Cloud Gateway's proxy exchange, one controller method per route

## Decision Outcome

Chosen option: **1, Spring Cloud Gateway Server Web MVC** (`spring-cloud-starter-gateway-server-webmvc`), from the Spring Cloud 2026.0 release train, which supports Spring Boot 4.2.

- The gateway runs like the services: servlet stack, virtual threads, Spring Security's servlet configuration and MockMvc tests.
- In phase 1 the gateway has only its health probes. Phase 5 adds the routes under `/api/v1`, JWT validation, CORS, security headers and the rate limit.
- The rate limit filter that comes with the Web MVC flavor uses Bucket4j, which is outside the stack (§4). Phase 5 chooses between Bucket4j, with its own ADR and the owner's approval, and a small filter on Resilience4j's rate limiter, which the stack already includes.

### Consequences

- Good, because the whole backend shares one programming model, and blocking calls cost little on virtual threads.
- Good, because the gateway is tested with the same tools as the services.
- Bad, because the Web MVC flavor is younger than the WebFlux one, with fewer built-in filters and fewer examples.
- Neutral, because a streamed response, if the assistant ever streams its answers, needs to be checked through the gateway in that phase.

### Confirmation

- The gateway's build uses `spring-cloud-starter-gateway-server-webmvc`, with the Spring Cloud BOM that ADR-0002 records.
- In phase 5, every route has tests for allowed and denied access (§3.6).

## Pros and Cons of the Options

### Spring Cloud Gateway Server Web MVC

- Good, because it matches the services' stack and their virtual threads.
- Good, because routes are declared in configuration or as router functions, and tested with MockMvc.
- Bad, because its rate limit filter needs Bucket4j.

### Spring Cloud Gateway Server WebFlux

- Good, because it is the original flavor, with the most built-in filters and documentation, and its non-blocking I/O suits a proxy.
- Bad, because it brings a second programming model, Reactor, with its own debugging and testing style, for a gain that the project's load does not need: listings at 50 requests per second (§5.5).
- Bad, because its built-in rate limiter is backed by Redis, which is outside the stack.

### Proxy exchange in a plain Spring Web MVC application

- Good, because each route is an ordinary controller method.
- Bad, because routing, filters and header handling are written by hand.

## More Information

- [Spring Cloud Gateway reference](https://docs.spring.io/spring-cloud-gateway/reference/)
- Phase 5 links this decision to the ADRs on authentication (ADR-0007) and resilience policies (ADR-0013).
