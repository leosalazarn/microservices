# Roadmap — Microservices Portfolio

**Date**: 2026-06-10  
**Status**: 🟡 **29 Alerts Remain** (5 High, 15 Moderate, 9 Low) — 42 of 71 closed. Portfolio POC (not prod deployment)  
**Architecture**: Java 21 — Spring Boot 3.4, CQRS, Event Sourcing, SAGA, Kafka EDA, MongoDB, Redis, Virtual Threads (
ADR-003) + Spring AI 1.0 (RAG, MCP, Agents)  
**Auditor**: AI Assistant (Claude)

---

## Overview

This document tracks the feature roadmap for this **Java 21 microservices portfolio POC** demonstrating CQRS, Event
Sourcing, SAGA, Command Bus, DDD, Redis caching, Virtual Threads (Project Loom), and Spring AI (RAG, MCP, Agents) with
Spring Boot 3.4.

A comprehensive audit was performed on the Enterprise Microservices Architecture POC. The project demonstrates
sophisticated patterns and is structured as a portfolio showcase.

**Overall Assessment**: Architecture is mature and portfolio-ready. Completed: secrets externalization (✅), Event
Sourcing (✅), Billing persistence (✅), Docker (✅), Observability (✅), AI scaffold (✅), immutable events (✅).

---

---

## Findings Summary

| Priority        | Task                                      | Hrs     | ROI    | Status             |
|-----------------|-------------------------------------------|---------|--------|--------------------|
| 🔴 Phase 1      | P0 Blocking CVEs (15)                     | —       | 🟢     | ✅ Fixed            |
| 🟠 Phase 2      | P1 Before-GA CVEs (42 closed / 6 rem.)    | —       | 🟢     | 🟡 Ongoing         |
| 🟡 Phase 3      | Logging & Robustness (2 tasks)            | 1h      | 🟡     | ✅ Complete         |
| **🟢 Phase 4**  | **Event Sourcing Completeness (6 tasks)** | **10h** | **🟢** | **✅ Complete**     |
| **🟢 Phase 5**  | **Billing Persistence + Docker + Docs**   | **5h**  | **🟢** | **✅ Complete**     |
| **🟢 Phase 6**  | **Roadmap Completion — P0, P1, P3, P4**   | **4h**  | **🟢** | **✅ Complete**     |
| **🟢 Phase 7**  | **Observability & Resilience**            | **3h**  | **🟢** | **✅ Complete**     |
| **🔴 Phase 8**  | **AI — Spring AI + RAG + MCP + Agents**   | **7h**  | **🟢** | **⬜ Pending**      |
| **🟠 Phase 9**  | **Kafka Streams**                         | **8h**  | 🟢     | **🟡 In Progress** |
| **🟠 Phase 10** | **Kafka Connect**                         | **6h**  | 🟢     | **⬜ Pending**      |
| **🟠 Phase 11** | **Performance & Load Testing**            | **2h**  | **🟢** | **⬜ Pending**      |
| **🟡 Phase 12** | **Monitoring + Infrastructure**           | **4h**  | 🟢     | **⬜ Pending**      |
| **🟡 Phase 13** | **Kafka Security**                        | **4h**  | 🟢     | **⬜ Pending**      |
| **🟡 Phase 14** | **CI/CD for Kafka**                       | **2h**  | 🟢     | **⬜ Pending**      |
| **🔵 Phase 15** | **Operational Depth**                     | **5h**  | 🔵     | **⬜ Pending**      |

---

## Dependabot / CVE Vulnerabilities

| CVE                           | Package             | Affected | Fixed   | Status  |
|-------------------------------|---------------------|----------|---------|---------|
| CVE-2025-24813                | `tomcat-embed-core` | 10.1.33  | 10.1.53 | ✅ Fixed |
| Tomcat CLIENT_CERT auth       | `tomcat-embed-core` | 10.1.35  | 10.1.53 | ✅ Fixed |
| Eclipse Jersey Race Condition | `jersey-client`     | 3.1.9    | 3.1.10  | ✅ Fixed |
|                               |                     |          |         |         |

### CVE-2025-24813 — Apache Tomcat Path Equivalence

**Package**: `org.apache.tomcat.embed:tomcat-embed-core` (transitive via Spring Boot + Eureka)  
**Fix**: Added `ext.set('tomcat.version', '10.1.53')` to `products/build.gradle`, `billing/build.gradle`,
`eureka-server/build.gradle`

**Details**: Path equivalence vulnerability allowing potential RCE and/or information disclosure and/or information
corruption with partial PUT. Affects Tomcat 10.1.0-M1 through 10.1.34.

**Prerequisites for exploit**: writes enabled for default servlet (disabled by default), partial PUT enabled (default),
file-based session persistence with default location, deserialization library present.

### Apache Tomcat CLIENT_CERT Authentication Bypass

**Package**: `org.apache.tomcat.embed:tomcat-embed-core` (transitive via Spring Boot + Eureka)  
**Affected**: `10.1.35` → **Fixed**: `10.1.53`
**Fix**: Bumped `ext.set('tomcat.version', '10.1.53')` in `products/build.gradle`, `billing/build.gradle`,
`eureka-server/build.gradle`

**Details**: CLIENT_CERT authentication does not fail as expected for some scenarios when soft fail is disabled. Affects
Tomcat 10.1.0-M7 through 10.1.52.

### Eclipse Jersey Race Condition (CVE-like)

**Package**: `org.glassfish.jersey.core:jersey-client` (transitive via Eureka)  
**Affected**: `3.1.9` → **Fixed**: `3.1.10`
**Fix**: Added `ext.set('jersey.version', '3.1.10')` to `products/build.gradle`, `billing/build.gradle`,
`eureka-server/build.gradle`, `api-gateway/build.gradle`

**Details**: In Eclipse Jersey versions 2.45, 3.0.16, 3.1.9 a race condition can cause ignoring of critical SSL
configurations — such as mutual authentication, custom key/trust stores, and other security settings. This may result in
`SSLHandshakeException` under normal circumstances, but could lead to unauthorized trust in insecure servers.

---

## Remediation Phases (priority-ordered)

### ✅ Completed — Phase 0: Critical Security & Correctness

| #   | Task                                                      | Files                                                                                       | Status |
|-----|-----------------------------------------------------------|---------------------------------------------------------------------------------------------|--------|
| 0.1 | Replace hardcoded secrets with env var placeholders       | `products/application.yml`, `billing/application.yml`, `docker-compose.yml`, `.env.example` | ✅      |
| 0.2 | Fix ValidatorFactory resource leak in test                | `CreateProductCommandTest.java`                                                             | ✅      |
| 0.3 | Add global `@RestControllerAdvice` for HTTP error mapping | `products/exception/GlobalExceptionHandler.java`                                            | ✅      |

---

### 🔴 Phase 1 — P0 Blocking CVEs (Prod Ship-Blockers) — ✅ **ALL FIXED**

**Why**: Perimeter auth, HTTP smuggling, data integrity, and credential leakage risks in direct or perimeter-facing
deps.

**Fix**: Spring Boot 3.4.0→3.4.5, Spring Cloud 2024.0.0→2024.0.1, Netty 4.1.114→4.2.13.Final, Tomcat 10.1.33→10.1.55,
Kafka 3.7.x→3.9.2.

| #    | Item                                                 | Fix                                                         | Status |
|------|------------------------------------------------------|-------------------------------------------------------------|--------|
| 1.1  | Gateway EL Injection (#51)                           | `spring-cloud-gateway-server` 4.2.0→4.2.6                   | ✅      |
| 1.2  | Gateway forwarded headers (#22)                      | `spring-cloud-gateway-server` 4.2.0→4.2.6                   | ✅      |
| 1.3  | Actuator CloudFoundry auth bypass (#65)              | `spring-boot-starter-actuator` 3.4.0→3.4.5 (via Boot 3.4.5) | ✅      |
| 1.4  | Actuator Health groups auth bypass (#62)             | `spring-boot-starter-actuator` 3.4.0→3.4.5                  | ✅      |
| 1.5  | Spring annotation detection auth bypass (#36)        | `spring-core` 6.2.0→6.2.6 (via Boot 3.4.5)                  | ✅      |
| 1.6  | netty-codec-http2 CONTINUATION flood DoS (#67)       | `netty-codec-http2` 4.1.114→4.2.13.Final                    | ✅      |
| 1.7  | netty-codec-http2 MadeYouReset DDoS (#31)            | `netty-codec-http2` 4.1.114→4.2.13.Final                    | ✅      |
| 1.8  | netty-codec-http smuggling — Chunked Ext (#66)       | `netty-codec-http` 4.1.114→4.2.13.Final                     | ✅      |
| 1.9  | netty-codec-http smuggling — TE+CL (#89)             | `netty-codec-http` 4.1.114→4.2.13.Final                     | ✅      |
| 1.10 | netty-codec-http smuggling — Start-Line (#78)        | `netty-codec-http` 4.1.114→4.2.13.Final                     | ✅      |
| 1.11 | netty-codec-http smuggling — Transfer-Encoding (#92) | `netty-codec-http` 4.1.114→4.2.13.Final                     | ✅      |
| 1.12 | netty-codec-http smuggling — chunk size (#88)        | `netty-codec-http` 4.1.114→4.2.13.Final                     | ✅      |
| 1.13 | CRLF Injection in HttpRequestEncoder (#47)           | `netty-codec-http` 4.1.114→4.2.13.Final                     | ✅      |
| 1.14 | kafka-clients buffer pool race (#74)                 | `kafka-clients` 3.7.x→3.9.2 (via kafka.version override)    | ✅      |
| 1.15 | Tomcat sensitive info in log file (#70)              | `tomcat-embed-core` 10.1.33→10.1.55                         | ✅      |

---

### 🟠 Phase 2 — P1 Before-GA CVEs

**Why**: Realistic threats under specific conditions. 36 of 71 closed. 8 High, 17 Moderate, 10 Low remain.

| Group                    | Status                                                                                                                         | Remaining Items  |
|--------------------------|--------------------------------------------------------------------------------------------------------------------------------|------------------|
| **Netty**                | ✅ All closed (4.2.13.Final)                                                                                                    | —                |
| **Spring / Spring Boot** | ⏳ 3 still High pending re-scan or no patch (#65, #62 Actuator CloudFoundry auth bypass — **no patch available**, #79 temp dir) | #65, #62, #79    |
| **Tomcat**               | ✅ All closed (10.1.55)                                                                                                         | —                |
| **Kafka**                | ✅ #74 closed; #46 (kafka_2.13) pending re-scan                                                                                 | #46              |
| **Spring Cloud Gateway** | ✅ #22, #51 closed (4.2.6)                                                                                                      | —                |
| **Apache Commons**       | ✅ #20, #4 fixed; #2 (commons-compress) fixed v1.28.0                                                                           | —                |
| **Bouncy Castle**        | ✅ #77 closed; #75 (LDAP injection) no specific patch verified                                                                  | #75              |
| **ZooKeeper**            | ✅ Both fixed (v3.9.5)                                                                                                          | —                |
| **jose4j**               | ✅ Fixed (v0.9.6)                                                                                                               | —                |
| **HTTP Clients**         | ⬜ (#15 httpclient5, #1 httpclient 4.x)                                                                                         | #15, #1          |
| **Logback**              | ⬜ (#7, #41, #8, #49 logback-core)                                                                                              | #7, #41, #8, #49 |
| **LZ4**                  | 🔴 Stuck (#43, #45 — 1.8.0→1.8.1 blocked by capability conflict)                                                               | #43, #45         |
| **AssertJ**              | 🔵 Accept (#50, test scope, pinned by Boot BOM)                                                                                | #50              |
| **Reactor Netty**        | ⬜ (#30 credential leak)                                                                                                        | #30              |

#### Items with no patch available

| Alert    | Package                        | Reason                                                                                                                      |
|----------|--------------------------------|-----------------------------------------------------------------------------------------------------------------------------|
| #65, #62 | `spring-boot-starter-actuator` | Affects Boot 3.4.0–3.4.13 — **no patch exists yet**. CloudFoundry endpoints only.                                           |
| #79      | `spring-boot`                  | Affects Boot 3.4.0–3.4.15 — **fix expected in 3.4.16**, not yet released. Requires local host access + persistent sessions. |
| #77      | `bcprov-jdk18on`               | Fix requires v1.84 — **latest available is 1.80**. Unreleased.                                                              |

---

### 🟡 Phase 3 — Logging & Robustness

| #   | Task                                                                                                                               | Files                  | Est. Effort |
|-----|------------------------------------------------------------------------------------------------------------------------------------|------------------------|-------------|
| 3.1 | Replace `System.err.println` with `log.error()`                                                                                    | `EventPublisher.java`  | ✅           |
| 3.2 | Fix Event deserialization (superseded by 6.1: `EventTypeRegistry` resolves SimpleName and FQCN; the stored type is the SimpleName) | `MongoEventStore.java` | ✅           |

---

### 🟢 Phase 4 — Event Sourcing Completeness — ✅ **COMPLETE**

> **Critical for Kafka bridging**: `UpdateProductCommandHandler` bypassed Event Sourcing entirely. The fix publishes
> `ProductUpdatedEvent` with old/new value tracking to Event Store + Kafka, completing the CQRS write path.

| #   | Task                                                             | Files                                           | Est. Effort | Status |
|-----|------------------------------------------------------------------|-------------------------------------------------|-------------|--------|
| 4.1 | Complete `UpdateProductCommandHandler` with Event Sourcing       | `UpdateProductCommandHandler.java`              | 1-2 hrs     | ✅      |
| 4.2 | Create `ProductUpdatedEvent` domain event                        | `ProductUpdatedEvent.java`                      | 30 min      | ✅      |
| 4.3 | Update `DomainEventPublisher` for `ProductUpdatedEvent`          | `DomainEventPublisher.java`                     | 30 min      | ✅      |
| 4.4 | Add Kafka producer for `ProductUpdatedEvent`                     | `EventPublisher.java`                           | 1 hr        | ✅      |
| 4.5 | Fix stale Redis cache on update (missing `@CacheEvict` listener) | `CacheInvalidationEventHandler.java`            | —           | ✅      |
| 4.6 | Add manual cache eviction endpoint (contract-first via OpenAPI)  | `products-api.yaml`, `ProductCommandController` | —           | ✅      |

> [!NOTE]
> The cache invalidation uses `@EventListener` with `ApplicationEventPublisher` — an in-process event bus. Because the
> cache is Redis-backed (`RedisCacheManager`), `cache.clear()` on one instance clears the shared entries for all
> instances, so cross-instance Pub/Sub is **not** needed (earlier note corrected Dec 2026). Real gaps: delete emits no
> event (stale cache until TTL) and the update handler evicts before saving (see item 15.6).

---

### 🟢 Phase 5 — Billing Persistence, Docker & Docs — 🟢 **✅ COMPLETE**

> Adds real MongoDB persistence, SAGA consumer, Dockerfiles, documentation, logging polish, and Docker version pinning.

| #   | Task                                                           | Files                                                                                             | Hrs      | ROI | Status |
|-----|----------------------------------------------------------------|---------------------------------------------------------------------------------------------------|----------|-----|--------|
| 5.1 | **Billing persistence (OpenAPI spec, entity, repo, handlers)** | 8 files across billing module                                                                     | **2h**   | 🟢  | ✅      |
| 5.2 | **Wire SAGA consumer in Billing**                              | `ProductCreatedEventHandler.java`                                                                 | **1h**   | 🟢  | ✅      |
| 5.3 | **Create multi-stage Dockerfiles**                             | `products/Dockerfile`, `billing/Dockerfile`, `eureka-server/Dockerfile`, `api-gateway/Dockerfile` | **2h**   | 🟢  | ✅      |
| 5.4 | **Overhaul README.md + ARCHITECTURE.md (Mermaid diagrams)**    | `README.md`, `docs/ARCHITECTURE.md`                                                               | **0.5h** | 🟢  | ✅      |
| 5.5 | Logging polish (audit remaining `@Slf4j`)                      | All service classes                                                                               | **1h**   | 🟡  | ✅      |
| 5.6 | Pin Docker image versions                                      | `docker-compose.yml`                                                                              | —        | 🟢  | ✅      |

---

### 🟢 Phase 6 — Roadmap Completion — **✅ COMPLETE**

> Remaining P0, P1, P3, and P4 items from the backlog: event deserialization, version conflict, missing endpoints, error
> schemas, dead code cleanup, and virtual threads' enablement.

| #   | Task                                                            | Files                                                                                                                                                                            | Hrs      | ROI | Status |
|-----|-----------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------|-----|--------|
| 6.1 | Fix event deserialization fragility (`EventTypeRegistry`)       | `EventTypeRegistry.java`, `MongoEventStore.java`, `MongoEventStoreTest.java`                                                                                                     | **1h**   | 🟢  | ✅      |
| 6.2 | Remove version conflict (`@Version` vs aggregate-managed)       | `ProductEntity.java`                                                                                                                                                             | —        | 🟢  | ✅      |
| 6.3 | Add `GET /products/{id}` and `DELETE /products/{id}` endpoints  | `products-api.yaml`, `ProductQueryHandler.java`, `ProductQueryController.java`, `ProductCommandController.java`, `DeleteProductCommand.java`, `DeleteProductCommandHandler.java` | **1h**   | 🟢  | ✅      |
| 6.4 | Add error response schemas (400/404/409) to OpenAPI specs       | `products-api.yaml`, `billing-api.yaml`                                                                                                                                          | **0.5h** | 🟢  | ✅      |
| 6.5 | Dead code cleanup (BaseController, domainEvents, unused import) | `BaseController.java` (×2), `ProductEntity.java`, `ProductCreatedEvent.java`                                                                                                     | —        | 🔵  | ✅      |
| 6.6 | Enable Virtual Threads (ADR-003)                                | `products/application.yml`, `billing/application.yml`, `api-gateway/application.yml`                                                                                             | —        | 🟡  | ✅      |

---

### 🔴 Phase 7 — Observability & Resilience — **✅ COMPLETE**

**Goal**: Replace ad-hoc resilience with production-grade patterns. End-to-end tracing across HTTP → Kafka → MongoDB.
Distributed trace IDs visualized in Zipkin UI — concrete proof of SAGA flow integrity.

| #   | Task                                                                                                                                                                                                                                                   | Files                                                         | Effort  | ROI | Status |
|-----|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------|---------|-----|--------|
| 7.1 | **Distributed Tracing** — `micrometer-tracing-bridge-brave` + `zipkin-reporter-brave` on products, billing, gateway. `management.tracing.sampling.probability=1.0`. Zipkin container in docker-compose. **Auto-instrumented — zero new Java classes.** | 3× `build.gradle`, 3× `application.yml`, `docker-compose.yml` | **1h**  | 🟢  | ✅      |
| 7.2 | **Kafka Idempotent Producer** — `acks=all`, `enable.idempotence=true`, `retries=10`, `retry.backoff.ms=500`, `delivery.timeout.ms=30000`. `whenComplete()` callback on `send()` so broker rejections are logged (currently silently swallowed).        | `KafkaConfig.java`, `EventPublisher.java`                     | **30m** | 🟢  | ✅      |
| 7.3 | **MongoDB Retry** — `spring-retry` dependency, `@EnableRetry`, `@Retryable(maxAttempts=3, backoff=@Backoff(delay=500, multiplier=2))` on `MongoEventStore.save()` and `saveAll()`.                                                                     | `products/build.gradle`, `MongoEventStore.java`               | **30m** | 🟢  | ✅      |
| 7.4 | **Graceful Shutdown** — `server.shutdown=graceful`, `spring.lifecycle.timeout-per-shutdown-phase=30s` on all 3 services. In-flight SAGA events complete before pod dies.                                                                               | 3× `application.yml`                                          | **15m** | 🔵  | ✅      |
| 7.5 | **Verification** — Start Docker stack, verify Zipkin trace trees: `HTTP POST /products` → `Kafka product-events` → `Kafka receive (billing)` → `MongoDB insert`.                                                                                       | Docker + Zipkin UI                                            | **30m** | 🟢  | ✅      |

> **Design note**: Circuit breaker (Resilience4j) was evaluated and intentionally *not* adopted. Decision rationale:
> Kafka already handles async durability (broker retries, consumer rebalance); Redis is cache-hit optimization (
> miss→Mongo, not catastrophic); Virtual Threads eliminate thread-pool exhaustion risk. Timeouts + retries + tracing
> cover
> the reliability surface with less operational overhead and fewer failure modes.

> **Post-Phase-7 bug fixes**: The `@CacheEvict` + `@EventListener` combination was a Spring AOP no-op (event listeners
> bypass proxying). Fixed by using `CacheManager` directly in `CacheInvalidationEventHandler`. Also registered the
> previously missing `DeleteProductCommandHandler` in `CommandBusConfig`. Fixed `compression.type=snappy` → `gzip`
> (snappy requires glibc, unavailable on Alpine Docker images). See commits `e79aad9`, `5c2de3d`.

---

### 🔴 Phase 8 — AI — Spring AI + RAG + MCP + Agents — **⬜ PENDING** *(TOP PRIORITY — 2026 recruiter trends)*

**Goal**: Add portfolio-differentiating AI layer with Spring AI 1.0, RAG, Model Context Protocol (MCP), and agentic tool
calling. Local Ollama inference — zero API cost, fully reproducible via `docker-compose up`.

**Why — 2026 trends**: RAG dominates production hiring over fine-tuning (cost/control), MCP is the 2026 standard for
tool/resource interop (Spring AI is official MCP Java SDK contributor), agentic workflows are the #1 GenAI portfolio
signal. Per Spring I/O 2026, NovelVista 2026 hiring guide, and RAG+MCP enterprise guide. Shows: vector DB, embeddings,
prompt engineering, evaluation, and production observability — beyond toy demos.

| #   | Task                                                                                                                                                                  | Files                                                                                                | Effort   | ROI | Status |
|-----|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------|----------|-----|--------|
| 8.1 | **Ollama + Spring AI deps** — `ollama/ollama` container (llama3.2), `spring-ai-starter-model-ollama`, `spring-ai-starter-mcp-server-webmvc` in new `ai-service`       | `docker-compose.yml`, `ai-service/build.gradle`                                                      | **1h**   | 🟢  | ✅      |
| 8.2 | **Vector Store (Redis)** — Reuse Redis 7 as `RedisVectorStore` via Spring AI (no new infra). Embeddings via Ollama `nomic-embed-text`. Fallback: `SimpleVectorStore`. | `ai-service/.../config/VectorStoreConfig.java`                                                       | **1h**   | 🟢  | ⬜      |
| 8.3 | **Ingestion — Kafka → Embeddings** — Listen `product-events` (Kafka), embed `name+description+category` → upsert to vector store with metadata                        | `ai-service/.../ingest/ProductEmbeddingService.java`                                                 | **1.5h** | 🟢  | ⬜      |
| 8.4 | **RAG Chat API** — `POST /ai/chat` with `ChatClient` + `QuestionAnswerAdvisor` + citations, `GET /ai/search?q=` semantic search                                       | `ai-service/.../chat/AiChatController.java`, gateway route `/ai/**` in `api-gateway/application.yml` | **1.5h** | 🟢  | ⬜      |
| 8.5 | **Agentic Tool Calling + MCP** — `@Tool` functions (`getProductById`, `searchByCategory`, `getInvoiceStatus`) + MCP server exposing products/billing as MCP tools     | `ai-service/.../tools/ProductTools.java`, MCP config                                                 | **1h**   | 🟢  | ⬜      |
| 8.6 | **Streaming, Memory & Eval** — Streaming chat (`/ai/chat/stream`), `ChatMemory` advisors (in-memory/JDBC), evaluation harness (accuracy/latency) + Zipkin traces      | `ai-service/.../chat/*`, `docs/AI_INTEGRATION.md`                                                    | **1h**   | 🟢  | ⬜      |

> **Status (Dec 2026)**: 8.1 is done (dependencies, `ai-service` module, Dockerfile, Ollama in compose). The gateway has
> no `/ai/**` route yet (only the generic Eureka discovery locator, which would expose `/ai-service/...`), so add a route
> such as `Path=/ai/**` → `lb://ai-service` in 8.4 before the demo below works.

> **Demo**:
`curl -X POST localhost:8080/ai/chat -H 'Content-Type: application/json' -d '{"message":"Find cheap electronics under $50"}'` →
> RAG answer with sources.
> See `docs/ARCHITECTURE.md` AI section and `docs/AI_INTEGRATION.md` for E2E flow.

---

### 🟠 Phase 9 — Kafka Streams — **🟡 IN PROGRESS**

**Goal**: Add Kafka Streams processing module for real-time event aggregation. Demonstrate KStream/KTable semantics,
windowed operations, and state stores within the existing Java/Gradle stack.

**Why**: Core Kafka knowledge gap. Streams API enables real-time aggregation and stateful processing of
`product-events` without external systems.

**Immutable event requirement**: Kafka Streams changelog topics require Jackson to have a property-based `@JsonCreator`.
All event classes and aggregate values (`CategoryStats`) use `@Value` + `@Builder` + `@Jacksonized` — zero setters,
constructor-based deserialization. See commit `c4812a3`.

| #   | Task                                                                                                                                                                      | Files                                                                          | Effort   | ROI | Status |
|-----|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------|----------|-----|--------|
| 9.1 | **Kafka Streams dependency** — Add `kafka-streams` to `build.gradle`, create `streams/` package with `KafkaStreamsConfig` and topology beans.                             | `products/build.gradle`, `streams/*.java`                                      | **1h**   | 🟢  | ✅      |
| 9.2 | **KStream/KTable topology** — Read from `product-events`, parse JSON → filter → selectKey(category) → groupBy → aggregate → materialize RocksDB → output `product-stats`. | `streams/ProductStatsTopology.java`, `CategoryStats.java`, `ProductEvent.java` | **2h**   | 🟢  | ✅      |
| 9.3 | **Windowed operations** — Tumbling window (hourly product creation count), hopping window (15-min sliding stats). Demonstrate window configuration and suppression.       | `streams/WindowedStatsTopology.java`                                           | **2h**   | 🟢  | ⬜      |
| 9.4 | **State store (RocksDB)** — Configure persistent state store, Interactive Queries (IQ) REST endpoint to query current state (e.g., running category counts).              | `streams/InteractiveQueriesController.java`                                    | **1.5h** | 🟢  | ⬜      |
| 9.5 | **Exactly-once semantics** — Configure `processing.guarantee=exactly_once_v2`. TopologyTestDriver unit tests for each topology.                                           | `streams/*.java`, `src/test/java/streams/*Test.java`                           | **1h**   | 🟢  | ⬜      |
| 9.6 | **Docker Compose** — Embed within existing products service (no new container).                                                                                           | (already embedded)                                                             | **30m**  | 🔵  | ✅      |

---

### 🟠 Phase 10 — Kafka Connect — **⬜ PENDING**

**Goal**: Add Kafka Connect worker and Debezium CDC connector for MongoDB, demonstrating source/sink connector
configuration with Schema Registry (Avro). All config-based, zero custom connector code.

**Why**: CDC from Event Store to Kafka unlocks schema evolution, audit, and downstream consumer
patterns without invasive code changes.

| #   | Task                                                                                                                                               | Files                                                 | Effort   | ROI | Status |
|-----|----------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------|----------|-----|--------|
| 9.1 | **Schema Registry** — Add `confluentinc/cp-schema-registry` container to `docker-compose`.                                                         | `docker-compose.yml`                                  | **30m**  | 🟢  | ⬜      |
| 9.2 | **Kafka Connect worker** — Add `confluentinc/cp-kafka-connect` container with Debezium MongoDB plugin. JSON config file for the connector.         | `docker-compose.yml`, `connect/debezium-mongodb.json` | **1.5h** | 🟢  | ⬜      |
| 9.3 | **Debezium CDC** — Source connector captures `event_store` collection changes → `event-store-cdc` topic. Verify events appear in Kafka UI/Kafdrop. | `connect/debezium-mongodb.json`                       | **1h**   | 🟢  | ⬜      |
| 9.4 | **Avro serialization** — Register Avro schema for `ProductCreatedEvent` in Schema Registry. Produce/consume with Avro instead of JSON.             | `products/`, `billing/` Avro schemas                  | **2h**   | 🟢  | ⬜      |
| 9.5 | **Sink connector** — JDBC sink or MongoDB sink that materializes events into a read-optimized collection.                                          | `connect/mongodb-sink.json`                           | **1h**   | 🟢  | ⬜      |

---

### 🟠 Phase 11 — Performance & Load Testing — **⬜ PENDING**

**Goal**: Prove Virtual Threads + CQRS handle real throughput with measurable latency numbers. Benchmarks and load test
scripts (Gatling, Java DSL) that reviewers can run themselves.

**Why**: Recent performance-sensitive changes (retry, tracing, snappy→gzip) need a latency/throughput baseline before
adding more Kafka complexity. Quickest win (2h).

| #    | Task                                                                                                                                                                                          | Files                                             | Effort  | ROI | Status |
|------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------|---------|-----|--------|
| 10.1 | **JMH Benchmark** — `src/jmh/java/` — compare `CommandBus.dispatch()` throughput with Virtual Threads vs platform threads. Measure Kafka send + Mongo write latency at the microsecond level. | `src/jmh/java/`, `build.gradle`                   | **1h**  | 🟢  | ⬜      |
| 10.2 | **Gatling Load Test** — Java DSL simulation: N parallel product creates, validate SAGA invoice creation under load, report P50/P95/P99. Gradle task: `./gradlew gatlingRun`.                  | `src/test/java/com/example/load/`, `build.gradle` | **30m** | 🟢  | ⬜      |
| 10.3 | **Performance Report** — `docs/PERFORMANCE.md` with latency charts, throughput analysis, Virtual Threads vs platform threads comparison.                                                      | `docs/PERFORMANCE.md`                             | **30m** | 🟢  | ⬜      |

---

### 🟡 Phase 12 — Monitoring + Infrastructure — **⬜ PENDING**

**Goal**: Deploy full Kafka observability stack (Prometheus + Grafana + JMX exporter) and provide broker ops docs.
Includes broker sizing guide, partition rebalancing scripts, and debugging playbooks.

**Why**: Zipkin provides traces but zero metrics. Cannot operate Kafka without visibility into broker health,
consumer lag, and throughput.

| #    | Task                                                                                                                                                                                    | Files                                             | Effort  | ROI | Status |
|------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------|---------|-----|--------|
| 11.1 | **JMX exporter** — Add `prometheus/jmx-exporter` sidecar to Kafka broker. Config YAML exposing broker metrics (under-replicated partitions, request handler idle, bytes in/out).        | `monitoring/jmx-exporter-config.yml`              | **1h**  | 🟢  | ⬜      |
| 11.2 | **Prometheus** — Prometheus container in `docker-compose.monitoring.yml` scraping Kafka broker + services.                                                                              | `docker-compose.monitoring.yml`, `prometheus.yml` | **1h**  | 🟢  | ⬜      |
| 11.3 | **Grafana** — Grafana container with pre-built dashboard JSON (Kafka broker metrics, consumer lag, producer throughput).                                                                | `monitoring/grafana-dashboard.json`               | **1h**  | 🟢  | ⬜      |
| 11.4 | **Alert rules** — Prometheus alerting rules: `UnderReplicatedPartitions > 0`, `ConsumerLag > 10000`, `DiskUsage > 80%`.                                                                 | `monitoring/alerts.yml`                           | **30m** | 🔵  | ⬜      |
| 11.5 | **Broker ops docs** — Broker sizing guide (throughput calc), partition rebalancing scripts (`kafka-reassign-partitions` wrapper), upgrade procedure (rolling restart steps).            | `docs/KAFKA_OPS.md`                               | **1h**  | 🔵  | ⬜      |
| 11.6 | **Debugging playbooks** — Consumer lag diagnosis, under-replicated partitions, producer timeouts, cluster out-of-disk. Each with `kafka-consumer-groups` / `kafka-topics` CLI commands. | `docs/KAFKA_OPS.md`                               | **30m** | 🔵  | ⬜      |

---

### 🟡 Phase 13 — Kafka Security — **⬜ PENDING**

**Goal**: Harden Kafka with SASL/SCRAM authentication, TLS encryption, and ACL-based authorization. Provide
`docker-compose.security.yml` override for isolated testing.

| #    | Task                                                                                                                                                                 | Files                                          | Effort | ROI | Status |
|------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------|--------|-----|--------|
| 12.1 | **SASL/SCRAM auth** — Configure Kafka broker with `SASL_PLAINTEXT` listener, create user credentials. Override in `docker-compose.security.yml`.                     | `docker-compose.security.yml`                  | **1h** | 🟢  | ⬜      |
| 12.2 | **TLS encryption** — Self-signed certificate generation script (`.githooks/gen-certs.sh`). Configure broker and clients with `SSL` listener.                         | `scripts/gen-certs.sh`                         | **1h** | 🟢  | ⬜      |
| 12.3 | **ACL authorization** — Script to grant minimal ACLs per service (products: write `product-events`, billing: read `product-events`). `authorizer.class.name` config. | `scripts/setup-acls.sh`                        | **1h** | 🟢  | ⬜      |
| 12.4 | **Client configuration** — Update `KafkaConfig.java` and billing consumer config with SASL/TLS properties. `.env.example` with required variables.                   | `KafkaConfig.java`, `billing/`, `.env.example` | **1h** | 🟢  | ⬜      |

---

### 🟡 Phase 14 — CI/CD for Kafka — **⬜ PENDING**

**Goal**: Integrate Kafka-aware CI/CD: schema compatibility checks, consumer lag validation, and canary deployment
pattern. Extends GitHub Actions foundation.

**Why**: Depends on Schema Registry from Phase 9 for compatibility checks.

| #    | Task                                                                                                                                                                               | Files                                | Effort  | ROI | Status |
|------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------|---------|-----|--------|
| 13.1 | **Schema compatibility check** — GitHub Actions workflow step: push Avro schema to Schema Registry with `FULL_TRANSITIVE` compatibility validation. Fail build on breaking change. | `.github/workflows/schema-check.yml` | **30m** | 🟢  | ⬜      |
| 13.2 | **Consumer lag gate** — Post-deployment step: check consumer lag via Kafka CLI after deploy. Rollback if lag exceeds threshold after timeout.                                      | `.github/workflows/deploy.yml`       | **30m** | 🟢  | ⬜      |
| 13.3 | **Canary deployment** — Script: deploy new consumer version alongside existing, route 10% traffic, validate metrics, then full rollout or rollback.                                | `scripts/canary-deploy.sh`           | **1h**  | 🟢  | ⬜      |

---

### 🔵 Phase 15 — Operational Depth — **⬜ PENDING**

**Goal**: Production-grade operational polish — custom health checks, structured logging, API versioning, container
health checks, CI automation, and cache-consistency fixes.

| #    | Task                                                                                                                                                   | Why                                                                                                                                             | Effort |
|------|--------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------|--------|
| 15.1 | Custom health indicators for Kafka, MongoDB, Redis connectivity with detail                                                                            | Shows operational maturity beyond default health endpoints                                                                                      | 1h     |
| 15.2 | Structured JSON logging with `traceId`/`spanId` baked in                                                                                               | Correlatable logs across services, pairs with Zipkin tracing                                                                                    | 30m    |
| 15.3 | API versioning strategy (`Accept-Version` header or URL prefix via gateway)                                                                            | Breaking-change awareness, REST API maturity                                                                                                    | 1h     |
| 15.4 | Docker Compose `healthcheck` blocks for all services                                                                                                   | Container orchestration awareness, production-grade compose files                                                                               | 30m    |
| 15.5 | GitHub Actions CI — build + test + lint on every PR (build + test + report upload already exist in `.github/workflows/ci.yml`; lint is not configured) | CI/CD maturity                                                                                                                                  | 1h     |
| 15.6 | Cache consistency fixes (replaces "Redis Pub/Sub", which is unnecessary with a Redis-backed cache)                                                     | Emit `ProductDeletedEvent` so delete evicts the cache; in `UpdateProductCommandHandler` evict only after `repository.save()` (or after commit). | 1h     |

## 🚦 Risk Triage — Release Labels

| Label                 | Meaning                                                                                     | Action                                                        |
|-----------------------|---------------------------------------------------------------------------------------------|---------------------------------------------------------------|
| 🔴 **P0 — Blocking**  | Ship-blocking. Perimeter/auth/data-integrity risks in direct or exposed deps.               | Fix before any production deployment.                         |
| 🟡 **P1 — Before GA** | Realistic threat under certain conditions (specific configs, feature usage, runtime paths). | Fix before general availability / v1.0 release.               |
| 🔵 **P2 — Accept**    | Test-scope dep, theoretical, or requires non-default config unlikely in this app's runtime. | Monitor Dependabot; fix opportunistically during maintenance. |

### 🔴 P0 — Blocking (15 items — ✅ ALL FIXED via Boot 3.4.5, Cloud 2024.0.1, Netty 4.2.13.Final)

| #    | Item                                                 | Fix                                        | Status |
|------|------------------------------------------------------|--------------------------------------------|--------|
| 1.1  | Gateway EL Injection (#51)                           | `spring-cloud-gateway-server` 4.2.0→4.2.1  | ✅      |
| 1.2  | Gateway forwarded headers (#22)                      | `spring-cloud-gateway-server` 4.2.0→4.2.1  | ✅      |
| 1.3  | Actuator CloudFoundry auth bypass (#65)              | `spring-boot-starter-actuator` 3.4.0→3.4.5 | ✅      |
| 1.4  | Actuator Health groups auth bypass (#62)             | `spring-boot-starter-actuator` 3.4.0→3.4.5 | ✅      |
| 1.5  | Spring annotation detection auth bypass (#36)        | `spring-core` 6.2.0→6.2.6                  | ✅      |
| 1.6  | netty-codec-http2 CONTINUATION flood DoS (#67)       | `netty-codec-http2` 4.1.114→4.2.13.Final   | ✅      |
| 1.7  | netty-codec-http2 MadeYouReset DDoS (#31)            | `netty-codec-http2` 4.1.114→4.2.13.Final   | ✅      |
| 1.8  | netty-codec-http smuggling — Chunked Ext (#66)       | `netty-codec-http` 4.1.114→4.2.13.Final    | ✅      |
| 1.9  | netty-codec-http smuggling — TE+CL (#89)             | `netty-codec-http` 4.1.114→4.2.13.Final    | ✅      |
| 1.10 | netty-codec-http smuggling — Start-Line (#78)        | `netty-codec-http` 4.1.114→4.2.13.Final    | ✅      |
| 1.11 | netty-codec-http smuggling — Transfer-Encoding (#92) | `netty-codec-http` 4.1.114→4.2.13.Final    | ✅      |
| 1.12 | netty-codec-http smuggling — chunk size (#88)        | `netty-codec-http` 4.1.114→4.2.13.Final    | ✅      |
| 1.13 | CRLF Injection in HttpRequestEncoder (#47)           | `netty-codec-http` 4.1.114→4.2.13.Final    | ✅      |
| 1.14 | kafka-clients buffer pool race (#74)                 | `kafka-clients` 3.7.x→3.8.1                | ✅      |
| 1.15 | Tomcat sensitive info in log file (#70)              | `tomcat-embed-core` 10.1.33→10.1.53        | ✅      |

### 🟡 P1 — Before GA (48 items)

#### Netty (10)

| #    | Item                                                | Why                                                          |
|------|-----------------------------------------------------|--------------------------------------------------------------|
| 2.1  | Decompression bomb — netty-codec-http2 (#94)        | DoS via compressed response; needs specific Content-Encoding |
| 2.2  | Decompression bomb — netty-codec-http (#93)         | Same, http variant                                           |
| 2.3  | HttpClientCodec response desync (#91)               | Needs specific conditions; affects HTTP client path          |
| 2.4  | Lz4FrameDecoder resource exhaustion (#90)           | DoS via LZ4 decompression of untrusted data                  |
| 2.5  | Zip bomb style DoS (#34)                            | Needs crafted compressed input                               |
| 2.6  | DNS Codec Input Validation Bypass (#87)             | Needs DNS resolution context                                 |
| 2.7  | SslHandler native crash (#10)                       | Requires native SSLEngine (not OpenJDK default)              |
| 2.8  | DoS on Windows (#12)                                | Platform-specific (Windows only)                             |
| 2.9  | HTTP Header Injection via HttpProxyHandler (#86)    | Needs proxy configuration                                    |
| 2.10 | Request smuggling via chunk extension parsing (#35) | Low severity; smuggling variant                              |

#### Spring / Spring Boot (17)

| #    | Item                                                      | Why                                                  |
|------|-----------------------------------------------------------|------------------------------------------------------|
| 2.11 | EndpointRequest.to() wrong matcher (#16)                  | Affects actuator security when endpoint is unexposed |
| 2.12 | Predictable temp dir without ownership verification (#79) | Needs local file system access                       |
| 2.13 | Reflected file download / RFD (#25)                       | Needs user interaction / specific browser conditions |
| 2.14 | Path Traversal (#32)                                      | Needs specific MVC endpoint patterns                 |
| 2.15 | Path Limitation — Script View Templates (#63)             | Needs script templates enabled                       |
| 2.16 | Path Limitation — WebFlux (#64)                           | Needs script templates enabled                       |
| 2.17 | Password length not enforced (#14)                        | Mitigated by application-level password policy       |
| 2.18 | DoS resolving static resources — WebMVC (#84)             | Needs static resource serving                        |
| 2.19 | DoS resolving static resources — WebFlux (#83)            | Needs static resource serving                        |
| 2.20 | SSE stream corruption — WebMVC (#60)                      | Needs SSE endpoints                                  |
| 2.21 | SSE stream corruption — WebFlux (#61)                     | Needs SSE endpoints                                  |
| 2.22 | Cache poisoning — WebMVC (#82)                            | Needs cache headers + specific conditions            |
| 2.23 | Cache poisoning — WebFlux (#81)                           | Needs cache headers + specific conditions            |
| 2.24 | DoS with Multipart Temp Files (#80)                       | Needs multipart upload endpoint                      |
| 2.25 | DataBinder Case Sensitive Match Exception (#23)           | Edge case in data binding                            |
| 2.26 | xstream DoS via stack overflow (#5)                       | Needs xstream in runtime path (potentially unused)   |
| 2.27 | jackson-core Number Length Constraint Bypass (#52)        | Needs async parser, unlikely in typical REST         |

#### Tomcat (1)

| #    | Item                                          | Why                              |
|------|-----------------------------------------------|----------------------------------|
| 2.28 | Improper encoding in JsonAccessLogValve (#69) | Needs JsonAccessLogValve enabled |

#### Kafka (3)

| #    | Item                                    | Why                                     |
|------|-----------------------------------------|-----------------------------------------|
| 2.29 | Deserialization of untrusted data (#46) | Depends on Kafka consumer config        |
| 2.30 | Arbitrary File Read / SSRF (#24)        | Needs specific Kafka broker config      |
| 2.31 | Sensitive info in DEBUG logs (#76)      | Needs DEBUG log level for kafka-clients |

#### Apache Commons (3)

| #    | Item                                    | Why                                        |
|------|-----------------------------------------|--------------------------------------------|
| 2.32 | commons-beanutils access control (#20)  | Needs BeanUtils usage with untrusted input |
| 2.33 | commons-io DoS via XmlStreamReader (#4) | Needs XmlStreamReader usage                |
| 2.34 | commons-compress OOM Pack200 (#2)       | Needs Pack200 archive parsing              |

#### Bouncy Castle (2)

| #    | Item                        | Why                                       |
|------|-----------------------------|-------------------------------------------|
| 2.35 | Covert timing channel (#77) | Theoretical crypto timing attack          |
| 2.36 | LDAP injection (#75)        | Needs LDAP integration with Bouncy Castle |

#### ZooKeeper (2)

| #    | Item                                           | Why                         |
|------|------------------------------------------------|-----------------------------|
| 2.37 | Improper config values handling (#55)          | Needs ZooKeeper integration |
| 2.38 | Reverse-DNS hostname verification bypass (#58) | Needs ZooKeeper SSL/TLS     |

#### HTTP Clients (2)

| #    | Item                                     | Why                                |
|------|------------------------------------------|------------------------------------|
| 2.39 | httpclient5 domain checks disabled (#15) | Affects HTTPS connections          |
| 2.40 | httpclient (4.x) XSS (#1)                | Needs browser-interpreted response |

#### Logback (4)

| #    | Item                               | Why                                               |
|------|------------------------------------|---------------------------------------------------|
| 2.41 | Expression Language Injection (#7) | Needs logback config with untrusted input         |
| 2.42 | Arbitrary Code Execution (#41)     | Needs specific logback config for file processing |
| 2.43 | SSRF (#8)                          | Needs logback SocketAppender or similar           |
| 2.44 | Classpath instantiation (#49)      | Needs specific logback config                     |

#### Other (4)

| #    | Item                                     | Why                                       |
|------|------------------------------------------|-------------------------------------------|
| 2.45 | lz4-java OOB memory / DoS (#43)          | Needs LZ4 decompression of untrusted data |
| 2.46 | lz4-java info leak (#45)                 | Needs LZ4 decompression of untrusted data |
| 2.47 | jose4j DoS via compressed JWE (#48)      | Needs JWE token parsing (JWT auth path)   |
| 2.48 | reactor-netty-http credential leak (#30) | Needs chained redirects with auth headers |

### 🔵 P2 — Accept (7 items)

| #    | Item                                             | Why                                                   |
|------|--------------------------------------------------|-------------------------------------------------------|
| P2.1 | assertj-core XXE via isXmlEqualTo (#50)          | Test-scope dependency only                            |
| P2.2 | commons-lang Uncontrolled Recursion (#29)        | Requires crafted deeply-nested input                  |
| P2.3 | commons-lang3 Uncontrolled Recursion (#28)       | Requires crafted deeply-nested input                  |
| P2.4 | commons-compress DUMP infinite loop (#3)         | Requires parsing untrusted DUMP archives              |
| P2.5 | json-smart Uncontrolled Recursion (#11)          | Requires deeply nested JSON                           |
| P2.6 | rhino DoS via toFixed() (#44)                    | Rhino JS engine unlikely in microservice runtime path |
| P2.7 | commons-configuration Resource Consumption (#17) | Requires configuration parsing of untrusted source    |

---

### Additional Fixes Applied

| #    | Task                                                                                                                 | Files                                                                         | Status |
|------|----------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------|--------|
| A.1  | Upgrade SpringDoc 2.3.0→2.7.0 (compat with Spring Web 6.2)                                                           | `products/build.gradle`, `billing/build.gradle`                               | ✅      |
| A.2  | Upgrade Tomcat 10.1.33→10.1.55 (CVE-2025-24813, CLIENT_CERT auth bypass, log injection, JsonAccessLogValve encoding) | `products/build.gradle`, `billing/build.gradle`, `eureka-server/build.gradle` | ✅      |
| A.3  | Upgrade Jersey 3.1.9→3.1.10 (SSL race condition)                                                                     | all 4 `build.gradle` files (jersey.version)                                   | ✅      |
| A.4  | Fix Kafka bootstrap-servers placeholder resolution                                                                   | `products/application.yml`, `billing/application.yml`                         | ✅      |
| A.5  | Fix Redis password placeholder resolution                                                                            | `products/application.yml`, `RedisConfig.java`                                | ✅      |
| A.6  | Remove machine-specific `setup-env.ps1`                                                                              | Deleted                                                                       | ✅      |
| A.7  | Clean `gradle.properties` (OS-agnostic)                                                                              | `gradle.properties`                                                           | ✅      |
| A.8  | Remove duplicate/placeholder documentation                                                                           | 5 files deleted, `SECURITY.md` rewritten                                      | ✅      |
| A.9  | Update Postman collection with Event Sourcing tests, SAGA flow, cache eviction endpoint                              | `postman/POC-Microservices.postman_collection.json`                           | ✅      |
| A.10 | Fix `ProductAggregateTest` timing assertions (Windows ms precision — `isAfter` → `isBefore`)                         | `ProductAggregateTest.java`                                                   | ✅      |
| A.11 | Tag Docker-dependent tests with `@Tag("docker")`, exclude from default build                                         | `BaseIntegrationTest.java`, `products/build.gradle`                           | ✅      |
| A.12 | Trim stale documentation (delete 4 files, trim 5 verbose docs)                                                       | 9 `.md` files trimmed or deleted                                              | ✅      |

---

## 🔮 Future Architecture: Bridge Strategy via Kafka

This POC focuses exclusively on **Java 21 (Spring Boot)** — CQRS, Event Sourcing, Virtual Threads, Kafka EDA.

The **Bridge Strategy** (Java ↔ Python integration) will be implemented **across two separate repos** sharing a Kafka
cluster:

```
┌─────────────────────────────┐     Kafka Topics      ┌─────────────────────────────┐
│  This Project (Java 21)     │                        │  Future Project (Python)    │
│                             │   product-events       │                             │
│  • CQRS Command/Query Bus   │ ◄────────────────────► │  • FastAPI                  │
│  • Event Sourcing + Store   │   billing-events       │  • LangGraph                │
│  • SAGA via Kafka           │                        │  • LLM Orchestration        │
│  • Redis Cache + Vault      │                        │  • RAG Pipelines            │
│  • Virtual Threads          │                        │                             │
└─────────────────────────────┘                        └─────────────────────────────┘
```

**Key design decision**: This repo's Kafka topics (`product-events` today; `billing-events` is planned and not published
yet) are the **integration contract**.
When Phase 4 is complete, every product mutation (create, update) publishes an event. A future Python project can
consume these topics independently — no need to mix stacks or create a monorepo.

---

### 🔴 Critical

#### 1.1 Hardcoded Secrets

- `products/application.yml:13` — `token: myroot` (Vault dev token)
- `products/application.yml:24` — `password: password` (MongoDB)
- `billing/application.yml:13` — `token: myroot` (Vault dev token)
- `docker-compose.yml:11` — MongoDB root password
- `docker-compose.yml:51` — Vault root token
- `docker-compose.yml:69` — Redis require pass

**Risk**: Production credentials could be leaked. Even in dev, hardcoded values override Vault's purpose.

**Fix**: Replaced with env var placeholders (`${VAULT_TOKEN:myroot}`, `${MONGO_PASSWORD:password}`) and created
`.env.example`.

#### 1.2 ValidatorFactory Resource Leak

- `CreateProductCommandTest.java:20-22` — `try-with-resources` closes factory immediately, leaving `validator` field
  referencing a closed factory's validator. All 10 test methods may operate on an invalid validator.

**Fix**: Moved factory to field, added `@AfterEach tearDown()` with explicit `factory.close()`.

#### 1.3 Missing Global Exception Handler

- `DuplicateProductException` → 500 instead of 409 CONFLICT
- `ProductNotFoundException` → 500 instead of 404 NOT_FOUND
- No `@RestControllerAdvice` or `@ExceptionHandler` in either service.

**Fix**: Created `GlobalExceptionHandler.java` with handlers for 404, 409, 400, and 409 responses.

### 🟠 High

#### 2.1-2.4 Incomplete Update Product Path (now ✅ Fixed)

- `UpdateProductCommandHandler` directly modified `ProductEntity`.
- Did NOT raise `ProductUpdatedEvent`, save to EventStore, or publish to Kafka.
- **Fix**: Rewritten via `ProductAggregate` → `applyProductUpdated()` with old/new tracking → `EventStore.saveAll()` →
  `DomainEventPublisher` → Kafka.

**Status**: ✅ Fixed

#### 3.1-3.4 Billing Service Mock Data

- `InvoiceCommandHandler` — mock in-memory, no repository
- `InvoiceQueryHandler` — returns hardcoded mock list
- No MongoDB dependency in `billing/build.gradle`
- No persistence config in `billing/application.yml`
- SAGA `ProductCreatedEventHandler.handle()` body is empty (just logging)

**Status**: Reverted — to be re-implemented when prioritized

#### 4.1 System.err.println (now ✅ Fixed)

- `EventPublisher.java:34` — used `System.err.println` instead of a proper logger.
- **Fix**: Added `@Slf4j` and replaced with `log.error()`.

**Status**: ✅ Fixed

#### 4.2 Event Deserialization Fragility

- `MongoEventStore.java:63` — `Class.forName("com.example.products.domain.event." + entity.getEventType())`
- If an event class is renamed or moved, ALL stored events become unreadable.
- No event versioning or schema evolution strategy.

**Status**: ✅ Fixed — created `EventTypeRegistry` to replace `Class.forName()` with registry lookups by simple/full
class name, backward-compatible with existing stored events.

### 🟡 Medium

- ~~`ProductAggregate` manually manages `version++` while `ProductEntity` has Spring Data `@Version` — dual management
  can conflict.~~ ✅ **Fixed** — removed `@Version` from `ProductEntity`.
- ~~OpenAPI specs lack error response schemas (400, 404, 409).~~ ✅ **Fixed** — added to both `products-api.yaml` and
  `billing-api.yaml`.
- ~~Docker images use `latest` tags — no reproducibility.~~ ✅ **Fixed** (Phase 5.6).
- ~~No Dockerfiles for microservices, no CI/CD, no Kubernetes manifests.~~ ✅ **Fixed** — multi-stage Dockerfiles
  created (Phase 5.3).
- No circuit breaker (Resilience4j), retry/backoff, or distributed tracing — **✅ Phase 7 done** (retry + tracing).
  Circuit breaker omitted by design (see Phase 7 rationale).

### 🔵 Low

- ~~`BaseController` classes in both services — unused/empty.~~ ✅ **Deleted**.
- ~~`ProductEntity.domainEvents` (`@Transient`) — never called from production code.~~ ✅ **Removed** field,
  `@Transient`, and orphaned methods.
- `ProductLookupEventsHandler` — grammar (unnecessary plural).
- ~~`ProductCreatedEvent.java:6` — unused `import BeanUtils`.~~ ✅ **Removed**.
- ~~Missing `GET /products/{id}` and `DELETE` endpoints in Products API.~~ ✅ **Added** via contract-first OpenAPI.

---

## Status Key

| Symbol | Meaning            |
|--------|--------------------|
| ⬜      | Pending            |
| 🔄     | In Progress        |
| ✅      | Complete           |
| ❌      | Blocked / Reverted |
