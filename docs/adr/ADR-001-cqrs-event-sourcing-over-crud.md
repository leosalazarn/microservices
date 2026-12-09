# ADR-001: CQRS + Event Sourcing over Traditional CRUD

**Status**: Accepted  
**Date**: 2026-05-15  
**Deciders**: Tech Lead (Architectural Decision)  
**Driver**: Need for audit trail, temporal queries, and decoupled read/write paths in a multi-microservice domain

## Context

The Products service needs to handle product mutations (create, update, delete) while supporting:

- Full audit history of all changes
- Ability to reconstruct state at any point in time
- Publishing events to Kafka for downstream consumers (Billing, future AI services)
- Transactional consistency across aggregates (**not achieved today**, see Implementation Status)

A traditional CRUD approach (direct `save()` to MongoDB) was the simpler alternative, but fails on audit and
event-driven requirements without additional ceremony.

## Decision

Use **CQRS (Command Query Responsibility Segregation)** with **Event Sourcing**:

```
Command Path: Controller → CommandBus → CommandHandler → (save ProductEntity) → Aggregate events → EventStore → Kafka
Query Path:   Controller → QueryHandler → Redis cache → MongoDB (ProductEntity)
```

### Key implementation choices

- **Command Bus**: In-memory dispatcher with middleware for validation + logging
- **Event Store**: MongoDB-backed append-only log (`EventStoreEntity` collection)
- **Read Model**: the same MongoDB document (`ProductEntity`) the command handler writes synchronously (not a separate
  projection built from events)
- **Kafka Publishing**: `EventPublisher` publishes domain events to `product-events` topic

## Consequences

### Positive

- Complete audit trail — every state change is recorded permanently
- Temporal queries — events carry a version, so rebuilding past state is possible in principle; replay is **not
  implemented yet**
- Event-driven integration — Kafka topics are the integration contract for downstream services
- Clear separation — read and write concerns evolve independently

### Negative

- Higher complexity — 2x the classes versus naive CRUD
- Event versioning — renaming event classes breaks deserialization of stored events (mitigated by `EventTypeRegistry`,
  which resolves both
  the simple name and the FQCN; the simple name is what gets stored)
- Read model eventual consistency — in the current implementation read and write share one collection, so reads are
  immediately consistent with writes (except for cache TTL)

## Alternatives Considered

### Plain CRUD with `@Version` optimistic locking

- **Rejected**: No audit trail, no event stream for Kafka, no temporal queries
- Would require adding an explicit `AuditEntry` entity + event publishing layer, reimplementing Event Sourcing poorly

### CRUD with MongoDB Change Streams

- **Rejected**: Ties event consumption to MongoDB infrastructure; harder to test; no explicit domain events
- Change Streams push database-level diffs (not domain events), coupling consumers to DB schema

## Implementation Status (reviewed Dec 2026)

The implementation is **CQRS with an append-only event log**, not full Event Sourcing: current state is stored in
`ProductEntity`, aggregates are loaded from it, and `MongoEventStore.getEvents()` is not used to rehydrate them. Delete
is
a soft delete that emits no event. Event-store append and Kafka publish are not atomic with the entity save (no outbox).
See `docs/ARCHITECTURE.md#implementation-status--known-gaps`. Moving to full Event Sourcing would mean replaying events
to
build state and treating `ProductEntity` as a projection.

## Related ADRs

- ADR-002: Choreographed SAGA over Orchestrated
- ADR-003: Virtual Threads over Reactive Stack
