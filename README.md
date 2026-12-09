# Enterprise Microservices Architecture

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2024.0.1-blue.svg)](https://spring.io/projects/spring-cloud)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A POC demonstrating **CQRS with an append-only event log**, **event-driven (choreographed) integration** and a Kafka
Streams aggregation with Spring Cloud, Kafka, MongoDB and Redis. See
[Implementation Status & Known Gaps](docs/ARCHITECTURE.md#implementation-status--known-gaps) for what is and is not
production-grade yet.

---

## Quick Links

| Guide                                | Description                                                     |
|--------------------------------------|-----------------------------------------------------------------|
| [Quick Start](docs/QUICKSTART.md)    | Get running in 5 minutes                                        |
| [Architecture](docs/ARCHITECTURE.md) | System design, patterns, diagrams                               |
| [Docker Setup](docs/DOCKER.md)       | Infrastructure + service containerization                       |
| [ADR Library](docs/adr)              | Architecture Decision Records                                   |
| [Roadmap](docs/ROADMAP.md)           | Phases & feature roadmap — AI (RAG+MCP), Streams, Connect, etc. |

## Service Catalog

| Service              | Purpose                                                                                                     | Port                                  |
|----------------------|-------------------------------------------------------------------------------------------------------------|---------------------------------------|
| **Eureka Server**    | Service registry & discovery                                                                                | `:8761`                               |
| **API Gateway**      | Centralized routing (Spring Cloud Gateway)                                                                  | `:8080`                               |
| **Products Service** | Product CRUD, CQRS, event log, Redis cache                                                                  | dynamic locally / `:8081` in Docker   |
| **Billing Service**  | Invoice management, Kafka consumer (SAGA step)                                                              | dynamic locally / `:8082` in Docker   |
| **AI Service**       | Scaffold only: Spring AI + Ollama + Redis vector store + MCP server deps (RAG/MCP code is Phase 8, pending) | `:8083` in Docker (container `:8080`) |
| **Ollama**           | Local LLM runtime (`llama3.2`, `nomic-embed-text`)                                                          | `:11434`                              |
| **MongoDB** (7.0)    | Document DB + event log (single node, no replica set)                                                       | `:27017`                              |
| **Kafka**            | Event streaming for SAGA choreography                                                                       | `:9092` host / `:19092` inside Docker |
| **Redis**            | Distributed query cache                                                                                     | `:6379`                               |
| **Vault**            | Secrets management                                                                                          | `:8200`                               |
| **Zipkin**           | Distributed tracing (Micrometer Tracing + Brave)                                                            | `:9411`                               |
| **Kafdrop**          | Kafka topic browser                                                                                         | `:9000`                               |
| **Kafka UI**         | Kafka management UI                                                                                         | `:8090`                               |

## Tech Stack

**Core**: Java 21 (Virtual Threads) · Spring Boot 3.4.5 · Spring Cloud 2024.0.1 · Spring AI 1.0.0 (scaffold) · Gradle
8.11.1

**Infrastructure**: MongoDB 7.0 · Apache Kafka 3.9.2 · Redis 7 · HashiCorp Vault · Netflix Eureka · Ollama (AI service
scaffold)

**Observability**: Zipkin (distributed tracing) · Micrometer Tracing Bridge Brave · Prometheus (planned) · Grafana (
planned)

**Messaging**: Kafka with gzip compression · idempotent producer (`acks=all`, `enable.idempotence=true`) · Spring Retry
on MongoDB writes

**API**: OpenAPI 3.0 (contract-first) · Swagger UI · SpringDoc

## Getting Started

```bash
# Start infrastructure (MongoDB, Kafka, Redis, Vault)
docker-compose up -d

# Build all services
./gradlew clean build -x test

# Start in order (separate terminals):
./gradlew :eureka-server:bootRun
./gradlew :api-gateway:bootRun
./gradlew :products:bootRun
./gradlew :billing:bootRun
```

See [QUICKSTART.md](docs/QUICKSTART.md) for Vault configuration and API verification steps.

> The `ai-service` module is not started by the commands above. Its `application.yml` uses Docker hostnames
> (`kafka`, `redis`, `ollama`) and port 8080, so run it with `docker-compose up -d --build ai-service` (see QUICKSTART).

## Swagger UI

| Service      | URL                                                    |
|--------------|--------------------------------------------------------|
| Products API | `http://localhost:8080/products/swagger-ui/index.html` |
| Billing API  | `http://localhost:8080/billing/swagger-ui/index.html`  |

## Testing

```bash
# Run all non-Docker tests
./gradlew test

# Run specific service
./gradlew :products:test
```

> Docker-dependent tests are tagged `@Tag("docker")` and excluded from default build.

## Contributing

1. Branch from `main`, follow existing patterns
2. Update OpenAPI specs for API changes
3. Add tests, run `./gradlew test`
4. Submit PR

Pre-push hook runs `./gradlew build` automatically.

---

## Additional Resources

- [Spring Cloud Docs](https://spring.io/projects/spring-cloud)
- [Event Sourcing (Martin Fowler)](https://martinfowler.com/eaaDev/EventSourcing.html)
- [CQRS (Martin Fowler)](https://martinfowler.com/bliki/CQRS.html)

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
