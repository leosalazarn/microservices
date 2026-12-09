# Architecture Documentation

This microservices architecture implements **CQRS with an append-only event log**, **event-driven (choreographed)
integration**
over Kafka, a **Kafka Streams** aggregation, and an **AI service scaffold** (Spring AI + Ollama; RAG/MCP/agents are
Phase 8,
not yet built) using Spring Cloud, MongoDB, Kafka, Redis, Ollama, and Java 21 Virtual Threads.

> Honest status: sections below describe the code as it is today. Anything not yet implemented is marked **planned**.
> See [Implementation Status & Known Gaps](#implementation-status--known-gaps) at the end.

---

## System Context

```mermaid
graph TB
    USER[("User / HTTP Client")]

    GW["API Gateway :8080"]

    EU["Eureka Server :8761"]

    PS["Products Service"]
    BS["Billing Service"]

    MONGO[("MongoDB :27017")]
    KAFKA["Kafka<br/>:9092 host / :19092 Docker network"]
    REDIS[("Redis :6379")]
    VAULT["Vault :8200"]

    USER -->|HTTP| GW
    GW --> PS
    GW --> BS
    GW --> AI
    AI["AI Service (scaffold, planned)<br/>host :8083 → container :8080"]
    OLLAMA[("Ollama :11434<br/>llama3.2 / nomic-embed-text")]
    PS --> EU
    BS --> EU
    AI --> EU
    PS --> MONGO
    PS --> KAFKA
    BS --> KAFKA
    AI --> KAFKA
    PS --> REDIS
    AI --> REDIS
    AI --> OLLAMA
    PS --> VAULT
    BS --> VAULT
    AI --> VAULT

    classDef infra fill:#f9f,stroke:#333,stroke-width:2px
    classDef service fill:#bbf,stroke:#333,stroke-width:2px
    classDef client fill:#dfd,stroke:#333,stroke-width:2px
    class MONGO,KAFKA,REDIS,VAULT infra
    class PS,BS,GW,EU service
    class USER client
```

> **Planned / not wired yet**: the `GW --> AI` route (the gateway has no `/ai/**` route; only the generic Eureka
> discovery
> locator exists), `AI --> KAFKA/REDIS/OLLAMA` flows (no ingestion code yet), and `AI --> VAULT` (Vault is disabled in
> `ai-service`). Only the dependencies, config, Dockerfile and compose entries exist.

---

## CQRS + Event Log Flow (as implemented)

```mermaid
sequenceDiagram
    participant Client
    participant Gateway
    participant CmdCtrl as "ProductCommandController"
    participant Bus as "CommandBus"
    participant Handler as "CreateProductCommandHandler"
    participant Mongo as "MongoDB (products + product_lookup)"
    participant Store as "EventStore (MongoDB event_store)"
    participant Pub as "DomainEventPublisher"
    participant Kafka as "Kafka (product-events)"
    participant Local as "In-process listeners"
    participant QueryCtrl as "ProductQueryController"
    participant QH as "ProductQueryHandler"
    participant Cache as "Redis cache (shared)"

    Note over Client,Cache: Command (write) path
    Client->>Gateway: POST /products
    Gateway->>CmdCtrl: route
    CmdCtrl->>Bus: dispatch(CreateProductCommand)
    Bus->>Bus: interceptors + Bean Validation
    Bus->>Handler: handle(command)
    Handler->>Mongo: existsByName (product_lookup)
    Handler->>Mongo: save ProductEntity (current state)
    Handler->>Handler: aggregate.applyProductCreated()
    Handler->>Store: saveAll(events) (append-only, @Retryable)
    Handler->>Pub: publishAll(events)
    Pub-->>Kafka: send (async, failures only logged)
    Pub->>Local: ApplicationEvent
    Local->>Mongo: ProductLookupEventsHandler saves lookup
    Local->>Cache: CacheInvalidationEventHandler clears "products"
    Handler-->>Client: 201 Created

    Note over Client,Cache: Query (read) path
    Client->>Gateway: GET /products
    Gateway->>QueryCtrl: route
    QueryCtrl->>QH: handle(query)
    QH->>Cache: lookup (@Cacheable, 10 min TTL)
    alt Cache hit
        Cache-->>QH: cached data
    else Cache miss
        QH->>Mongo: findByActiveTrue (same ProductEntity collection)
        Mongo-->>QH: results
        QH->>Cache: store
    end
    QH-->>Client: JSON
```

> The event store is **not** the source of truth: the write model is the `ProductEntity` document, and aggregates are
> rebuilt from it (`ProductAggregateMapper.toAggregate`). `MongoEventStore.getEvents()` exists but is not used by
> production code. Read and write sides share the same collection. Delete is a soft delete (`active=false`) and emits no
> event.

---

## Event-Driven Choreography (Products → Billing) — single forward step

```mermaid
sequenceDiagram
    participant Client
    participant Products as "Products Service"
    participant KafkaBroker as "Kafka (product-events)"
    participant Billing as "Billing Service"
    participant InvoiceDB as "MongoDB (Invoices)"

    Client->>Products: POST /products
    Products->>Products: save entity + append event
    Products-->>KafkaBroker: send ProductCreatedEvent (async)
    Products-->>Client: 201 Created

    Note over Products,Billing: Eventually consistent, at-least-once

    KafkaBroker-->>Billing: consume (header eventType=ProductCreatedEvent)
    Billing->>Billing: EventDispatcher → ProductCreatedEventHandler
    Billing->>InvoiceDB: save InvoiceEntity (customerId=0, amount=price)
```

> **What this is and is not**: it is event-driven choreography with one forward step. There is **no** `billing-events`
> topic, no `InvoiceCreated` event, no compensating transaction and no failure path back to Products (so it is not yet a
> full SAGA). `ProductUpdatedEvent` is published but Billing has no handler for it (logs "No handler found"). Billing's
> consumer is not idempotent and `EventDispatcher` swallows exceptions, so a poison message is acknowledged and lost.

---

## Event-Driven Cache Invalidation (as implemented)

```mermaid
sequenceDiagram
    participant Client
    participant Bus as "CommandBus"
    participant Handler as "Create/UpdateProductCommandHandler"
    participant Pub as "DomainEventPublisher"
    participant Listener as "CacheInvalidationEventHandler"
    participant Redis as "Redis (RedisCacheManager, shared)"

    Client->>Bus: dispatch(Create/UpdateProductCommand)
    Bus->>Handler: handle
    Handler->>Pub: publishAll(events)
    Pub->>Listener: ApplicationEventPublisher (in-process)
    Listener->>Redis: CacheManager.getCache("products").clear()
    Note over Redis: Keys products::all and products::<id> removed for ALL instances
```

> **Why there is no Redis Pub/Sub**: the cache itself lives in Redis (`RedisCacheManager`), so `cache.clear()` on any
> instance removes the shared entries for every instance. A local in-memory cache would need Pub/Sub broadcast; this
> design does not. (Earlier docs and Roadmap item "14.6" claimed otherwise; that was incorrect.)
>
> **Real gaps** (see Known Gaps): (1) `DeleteProductCommandHandler` emits no event, so deleted products stay cached for
> up
> to the 10-minute TTL; (2) `UpdateProductCommandHandler` publishes events (and therefore evicts) **before**
> `repository.save()`, so a concurrent read can re-cache the old state; (3) eviction is not tied to a transaction
> commit.
> See `CacheInvalidationEventHandler.java`.

---

## Core Patterns

### Event log (event-sourcing-lite)

Every state change is appended as an immutable event to the `event_store` collection, and the same events are published
to
Kafka. **Status**: this is an audit/integration log. Current state is persisted separately in `ProductEntity`, and
aggregates are not rebuilt by replaying events, so it is not full Event Sourcing yet (replay/rehydration is a possible
next step).

**Components**: `DomainEvent` interface, `ProductCreatedEvent`, `ProductUpdatedEvent`, `EventStore`, `EventStoreEntity`

**Event immutability**: All event classes and aggregate values use `@Value` + `@Builder` + `@Jacksonized` — zero
setters,
constructor-based Jackson deserialization, pure factory methods. This is required because Kafka Streams changelog topics
need `@Jacksonized` to provide Jackson with a property-based `@JsonCreator`. `@Builder` is mandatory for `@Jacksonized`
to take effect. Computed properties (e.g. `CategoryStats.getAveragePrice()`) use `@JsonIgnore` to prevent Jackson
serialization. See `CategoryStats.java`, `ProductCreatedEvent.java`, `ProductUpdatedEvent.java`, and `ProductEvent.java`
(in both products and billing services).

### CQRS (Command Query Responsibility Segregation)

- **Command Side** (Write): `CreateProductCommand` / `UpdateProductCommand` / `DeleteProductCommand` → Handler → (entity
  save + aggregate events). Delete is a soft delete with no event.
- **Query Side** (Read): `ProductQueryHandler` → `ProductRepository` (same MongoDB collection) → Model (cached via
  Redis). Reads and writes are separated in code, not yet in storage.

### Command Bus

Routes commands to registered handlers with validation and interceptor pipeline:

```
Controller → CommandBus.dispatch(command) → preProcess → Validation → Handler → postProcess → Result
```

### Choreography over Kafka (SAGA, single step)

Event-driven integration between services:

- Products publishes `ProductCreatedEvent` / `ProductUpdatedEvent` → Kafka `product-events` topic (record key is the
  constant `product.created` / `product.updated`, not the product id)
- Billing consumes `ProductCreatedEvent` → creates an `Invoice`; it ignores updates
- Producer side: idempotent producer (`acks=all`, `retries=10`) + gzip compression. Consumer side: no idempotency, no
  DLT, no compensation yet

### Event-Driven Cache Invalidation

```
Write → DomainEvent → ApplicationEventPublisher → @EventListener → CacheManager.clear("products") → shared Redis cleared
```

> **Note**: because the cache is Redis-backed, one eviction covers all instances (no Pub/Sub required). Remaining gaps
> are
> delete (no event) and eviction ordering on update. See the Cache section above and
`CacheInvalidationEventHandler.java`.

### Distributed Tracing

```
HTTP request → Gateway → Products/Billing → Zipkin collector (Micrometer Tracing + Brave)
```

Every service emits traces with `traceId` and `spanId`. All traces are collected by Zipkin at `http://localhost:9411`.
Spring Cloud Gateway and Spring Kafka auto-instrument — no custom Observation handlers needed.

### AI — RAG + MCP + Agentic (Phase 8)

```mermaid
sequenceDiagram
    participant Client
    participant Gateway
    participant AI as "AI Service :8083"
    participant VS as "Redis Vector Store"
    participant Ollama as "Ollama :11434"
    participant Kafka as "Kafka (product-events)"
    participant Products as "Products Service"

    Note over Kafka,AI: Ingestion (async)
    Products->>Kafka: publish ProductCreatedEvent
    Kafka-->>AI: consume event
    AI->>Ollama: embed(name+description+category)
    Ollama-->>AI: vector
    AI->>VS: upsert(vector + metadata)

    Note over Client,AI: RAG Query (sync)
    Client->>Gateway: POST /ai/chat {"message":"cheap electronics under $50"}
    Gateway->>AI: route
    AI->>VS: similaritySearch(queryVector, topK=5)
    VS-->>AI: relevant products
    AI->>Ollama: chat(prompt + context + tools)
    Ollama-->>AI: answer + citations
    AI-->>Gateway: {answer, sources}
    Gateway-->>Client: JSON

    Note over AI,Ollama: Agentic Tool Calling / MCP
    AI->>Products: @Tool getProductById / searchByCategory (MCP)
    Products-->>AI: product data
```

**Why this stack (2026 trends):** RAG dominates hiring over fine-tuning; MCP (Anthropic standard, Spring AI is official
Java SDK contributor) standardizes tool/resource interop; agentic workflows are the #1 GenAI portfolio signal. Spring AI
1.0 GA (May 2025) provides `ChatClient`, `QuestionAnswerAdvisor`, `VectorStore`, `ChatMemory`, and MCP starters on
Spring Boot 3.4. Ollama runs `llama3.2` + `nomic-embed-text` locally — zero API cost, fully reproducible via
`docker-compose up`.

**Flow:**

- **Ingest:** Kafka `product-events` → embed via Ollama → `RedisVectorStore` (reuses Redis 7, no new DB)
- **RAG:** `POST /ai/chat` → `QuestionAnswerAdvisor` retrieves top-K vectors → LLM answers with source citations (
  anti-hallucination)
- **Agents:** `@Tool` / MCP tools expose `getProductById`, `searchByCategory`, `getInvoiceStatus` as callable functions
- **Memory & Streaming:** `ChatMemory` advisors + `/ai/chat/stream` (SSE), Zipkin traces cover `ai-service` as well

**Current status**: only the scaffold exists (`ai-service/build.gradle` with Spring AI 1.0.0 Ollama/Redis-vector/MCP
starters, `application.yml`, `Dockerfile`, an empty `AiServiceApplication`, and `ollama` + `ai-service` entries in
`docker-compose.yml`). Ingestion, chat, tools, MCP tools and the gateway route (`/ai/**`) are Phase 8 work.
`docs/AI_INTEGRATION.md` will be created in Phase 8.6 and does not exist yet.

---

## Tech Stack

| Layer             | Technology                                                |
|-------------------|-----------------------------------------------------------|
| Framework         | Spring Boot 3.4.5 / Spring Cloud 2024.0.1                 |
| Language          | Java 21 (Virtual Threads — ADR-003)                       |
| Service Discovery | Netflix Eureka                                            |
| API Gateway       | Spring Cloud Gateway                                      |
| Database          | MongoDB 7.0 (single node)                                 |
| Event Streaming   | Apache Kafka 3.9.2 (gzip) + Kafka Streams (products)      |
| Cache / Vectors   | Redis 7 + Redis Vector Store (Spring AI)                  |
| AI / LLM          | Spring AI 1.0 + Ollama (llama3.2, nomic-embed-text) + MCP |
| Secrets           | HashiCorp Vault                                           |
| Tracing           | Zipkin · Micrometer Tracing Bridge Brave                  |
| Kafka Tools       | Kafdrop · Kafka UI                                        |
| API Docs          | OpenAPI 3.0.3 / Swagger UI / SpringDoc                    |

## ADRs

See `docs/adr/` for Architecture Decision Records:

- [ADR-001](adr/ADR-001-cqrs-event-sourcing-over-crud.md): CQRS + Event Sourcing over CRUD
- [ADR-002](adr/ADR-002-choreographed-saga-over-orchestrated.md): Choreographed SAGA
- [ADR-003](adr/ADR-003-virtual-threads-over-reactive.md): Virtual Threads over Reactive

---

## Implementation Status & Known Gaps

Reviewed against the code in Dec 2026. These are deliberate learning notes: each one is a talking point for architecture
discussions (what the pattern promises vs. what this POC does).

| #  | Area              | Today                                                                                                                                                                                  | Why it matters / fix direction                                                                                          |
|----|-------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------|
| 1  | Dual write        | `ProductEntity` save, event-store append and Kafka send are separate operations. Kafka `send` is async and failures are only logged.                                                   | Events can be lost or published for state that failed to persist. Fix: transactional **outbox** (+ Debezium, Phase 10). |
| 2  | Transactions      | `@Transactional` is used on handlers, but no `MongoTransactionManager` is configured and MongoDB runs single-node (no replica set), so it does not make the Mongo writes atomic.       | Multi-document ACID needs a replica set + transaction manager, or an outbox design that avoids it.                      |
| 3  | Event store role  | Append-only log; state is loaded from `ProductEntity`; `getEvents()` unused.                                                                                                           | Not full Event Sourcing: no replay, snapshots or projections yet.                                                       |
| 4  | Kafka key         | Constant per event type instead of `productId`.                                                                                                                                        | No per-product ordering guarantee and skewed partitions (topic has 3). Fix: key by aggregate id.                        |
| 5  | Billing consumer  | Not idempotent (duplicate delivery = duplicate invoice, `customerId=0`); `EventDispatcher` catches all exceptions (message acked, no retry/DLT); `ProductUpdatedEvent` has no handler. | At-least-once delivery requires idempotent consumers, retries/backoff and a dead-letter topic.                          |
| 6  | SAGA              | One forward step; no `billing-events`, no compensation.                                                                                                                                | Add `InvoiceCreated/Failed` events and a compensating action to be a real SAGA.                                         |
| 7  | Delete            | Soft delete; emits no event; does not evict cache; Streams/Billing never see it.                                                                                                       | Emit `ProductDeletedEvent`, evict cache, update stats.                                                                  |
| 8  | Cache ordering    | `UpdateProductCommandHandler` publishes (and evicts) before `repository.save()`.                                                                                                       | Evict after the state is persisted (or after commit).                                                                   |
| 9  | Streams semantics | `ProductStatsTopology` aggregates every event with a category and price, including `ProductUpdatedEvent`, so `count` means "events per category" rather than "products per category".  | Count only creates, or maintain per-product state in a KTable.                                                          |
| 10 | Duplicate names   | Uniqueness is check-then-act on `product_lookup`; the lookup row is written by an in-process listener after publish; the unique index is the real guard.                               | Race returns a Mongo duplicate-key error rather than `DuplicateProductException`.                                       |
| 11 | Security          | No authentication or authorization at the gateway; Vault runs in dev mode with a default token; default passwords live in `application.yml`/compose.                                   | For a Cloud/Solutions Architect profile, add OAuth2/OIDC at the gateway and real secret handling.                       |
| 12 | AI service        | Scaffold only; has hard-coded Docker hostnames and port 8080 (conflicts with the gateway if run via `bootRun`); no gateway route.                                                      | Phase 8.                                                                                                                |
