# CLAUDE.md - AI Development Assistant Integration

## 🤖 Overview

This file documents the integration and role of the AI Assistant (Claude) within the **Enterprise Microservices
Architecture** project. As an expert developer assistant, Claude provides real-time support for code generation,
architectural review, documentation maintenance, and infrastructure troubleshooting.

## 🚀 Project Knowledge Base

Claude maintains a deep understanding of this project's specific tech stack and architectural choices:

- **Language**: Java 21 (LTS) with Virtual Threads (ADR-003)
- **Framework**: Spring Boot 3.4.5 & Spring Cloud 2024.0.1 + Spring AI 1.0 (RAG, MCP, Agents)
- **Patterns**: Event Sourcing, CQRS, SAGA, Command Bus, DDD, RAG, Model Context Protocol (MCP)
- **Infrastructure**: MongoDB 7.0, Kafka 3.9.2, Redis 7 (Vector Store), HashiCorp Vault, Netflix Eureka, Ollama (
  llama3.2, nomic-embed-text)
- **API Strategy**: Contract-first with OpenAPI 3.0 and Swagger UI

## 🧠 Architectural Awareness

Claude is configured to assist with the following core patterns implemented in this POC:

### 1. CQRS & Command Bus

- Generation of Command Handlers and Query Handlers.
- Refactoring controllers to maintain separation of concerns.
- Troubleshooting the `CommandBus` dispatching logic and interceptors.

### 2. Event Sourcing

- Modeling Domain Events (e.g., `ProductCreatedEvent`).
- Assisting with MongoDB Event Store implementation and state reconstruction.
- Ensuring event immutability and versioning.

### 3. SAGA Pattern (Choreography)

- Configuring Kafka Producers and Consumers.
- Designing event-driven flows between `Products` and `Billing` services.
- Handling distributed transaction consistency.

### 4. Distributed Caching (Redis)

- Implementing `@Cacheable` and `@CacheEvict` strategies.
- Designing event-driven cache invalidation to maintain loose coupling.
- Monitoring Redis performance via CLI commands.

### 5. AI — RAG, MCP, Agents (Spring AI + Ollama) — *planned (Phase 8); only the `ai-service` scaffold exists today*

- Building `ai-service` with `ChatClient`, `QuestionAnswerAdvisor`, `RedisVectorStore`, and MCP server/client.
- Ingesting `product-events` (Kafka) → embeddings (`nomic-embed-text`) → vector store.
- Exposing `POST /ai/chat` (RAG with citations) and agentic `@Tool`/`MCP` functions for products/billing.

## 🛠️ Development Workflows

You can interact with Claude for:

- **Code Generation**: Creating boilerplate for new microservices, DTOs, or repositories.
- **Refactoring**: Improving SOLID compliance or simplifying complex business logic in Aggregates.
- **Documentation**: Automatically updating `.md` files based on recent code changes.
- **Troubleshooting**: Debugging Kafka connection issues, Vault secret injection, or Gateway routing errors.
- **API Design**: Reviewing and updating OpenAPI (`.yaml`) specifications.

## 📝 Recent AI Contributions

- **Phase 5.1 (Billing Persistence)**: MongoDB entities, repository, rewritten handlers with real MongoDB, wired SAGA
  consumer.
- **Phase 5.3 (Multi-stage Dockerfiles)**: Dockerfiles for all 4 services with `.dockerignore`, updated
  `docker-compose.yml`.
- **Phase 5.4 (Documentation Overhaul)**: README → landing page (98 lines), ARCHITECTURE.md with 4 Mermaid diagrams (C4
  context, CQRS, SAGA, cache invalidation).
- **Phase 5.5 (Logging Polish)**: Added `@Slf4j` to 8 classes (CommandBus, MongoEventStore, DomainEventPublisher,
  GlobalExceptionHandler, Create/UpdateProductCommandHandler, InvoiceCommandHandler, InvoiceQueryHandler), corrected 4
  `info`→`debug` downgrades. Zero silent catch blocks remain.
- **SAGA Flow Fixes (May 2026)**: Fixed SAGA deserialization — aligned `ProductEvent` fields with `ProductCreatedEvent`
  JSON (`productId`, `@JsonIgnoreProperties`), registered `JavaTimeModule` in billing `ObjectMapper`. Fixed Kafka Docker
  networking — containers now connect to `kafka:19092` (internal `PLAINTEXT`) instead of `kafka:9092` (`PLAINTEXT_HOST`
  advertises `localhost`). Fixed gateway routing — added catch-all `products-api`/`billing-api` routes with
  `RewritePath`. Fixed `optional:vault://` imports and Redis env var names (`SPRING_DATA_REDIS_*`). SAGA end-to-end
  verified: product creation → Kafka event → billing invoice creation.
- **Pre-push Git Hook**: Auto-detects `JAVA_HOME` from `$HOME/.jdks/`, runs `./gradlew build` before every push.
- **Documentation Indexing**: Assisted in the comprehensive review and indexing of all project documentation.
- **Kafka Configuration**: Refined Kafka consumer settings like `AUTO_OFFSET_RESET_CONFIG`.
- **Architectural Mapping**: Validated the 3-layer validation strategy and Command Bus implementation.
- **Assistant Integration**: Documenting the role of AI partners (Gemini and Claude) in the development lifecycle.
- **Phase 7 (Observability & Resilience, June 2026)**: Distributed tracing via Micrometer Tracing + Brave + Zipkin on
  products, billing, and gateway. Kafka idempotent producer with `acks=all`, `retries=10`, `enable.idempotence=true`.
  MongoDB retry with `@Retryable` (3 attempts, exponential backoff) on `MongoEventStore`. Graceful shutdown (30s
  timeout) on all 3 services. Added Kafdrop and Kafka UI for topic inspection.
- **Cache invalidation bug fix**: `@CacheEvict` + `@EventListener` was a Spring AOP no-op (event listeners bypass
  proxying). Replaced with direct `CacheManager` calls in `CacheInvalidationEventHandler.java`.
- **DeleteProductCommandHandler fix**: Missing from `CommandBusConfig.registerHandlers()` — registered the handler.
- **Snappy→gzip compression fix (June 2026)**: `compression.type=snappy` requires glibc (`ld-linux-x86-64.so.2`),
  unavailable on Alpine Docker images. Changed to `gzip` (pure Java `java.util.zip`) — restored broken SAGA event
  flow.
- **Immutable event classes (June 2026)**: Refactored `ProductCreatedEvent`, `ProductUpdatedEvent`, billing
  `ProductEvent`,
  streams `ProductEvent`, and `CategoryStats` to use `@Value`/`@Builder`/`@Jacksonized` — zero setters,
  constructor-based
  Jackson deserialization, pure factory methods. Required because Kafka Streams changelog topic serialization needs
  `@Jacksonized` to provide Jackson with a property-based Creator. `@Builder` is required for `@Jacksonized` to take
  effect. Added `@JsonIgnore` to `CategoryStats.getAveragePrice()` to prevent Jackson serialization of computed
  property.
  SAGA and Streams end-to-end verified after fix.
- **Roadmap reprioritized (AI-first, Aug 2026)**: New **Phase 8 AI (Spring AI + RAG + MCP + Agents, 7h)** promoted to
  top priority per 2026 recruiter trends (RAG+MCP+Agents as #1 portfolio signal). Roadmap now 15 phases: Phase 8 AI (
  pending) → Phase 9 Kafka Streams (8h, in-progress 8.1/8.2/8.6 done) → Phase 10 Kafka Connect (6h) → 11 Load Testing (
  2h) → 12 Monitoring (4h) → 13 Kafka Security (4h) → 14 CI/CD (2h) → 15 Operational Depth (5h). Total ~34-35h
  remaining.
- **Roadmap renumbered**: Was 14 phases sequential; now 15 with AI inserted at top.
- **Docs audit vs code (Dec 2026)**: Reconciled README/ARCHITECTURE/ADRs/ROADMAP with the actual code. Key corrections:
  cache is Redis-backed (no Pub/Sub needed), the event store is an append-only log (aggregates are loaded from
  `ProductEntity`, not replayed), SAGA is one forward step with no compensation, MongoDB is 7.0, `billing-events` does
  not exist yet, and `ai-service` has no gateway route yet. Known gaps are listed in `docs/ARCHITECTURE.md`.

## 📖 How to Interact

To get the most out of Claude in this project:

1. **Provide Context**: Mention specific files (e.g., "In `ProductAggregate.java`, implement...")
2. **Reference Patterns**: Use terms like "CQRS", "SAGA", or "Event Store" to ensure architectural alignment.
3. **Ask for Explanations**: Request deep dives into configuration classes like `KafkaConsumerConfig` or `RedisConfig`.
4. **Iterative Refinement**: Ask Claude to review code changes for SOLID compliance or potential performance
   bottlenecks.

---

## 🪝 Git Hooks

A pre-push hook at `.githooks/pre-push` runs `./gradlew build` before every push.
Docker-dependent integration tests (tagged `@Tag("docker")`) are excluded from the default build.

To enable locally:

```bash
git config core.hooksPath .githooks
```

---

**Claude is your partner in building production-grade distributed systems.** 🚀
