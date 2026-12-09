# Redis Integration

Redis is used as a **shared, distributed cache** on the query side of the CQRS design (cache-aside / lazy loading).

- **Cache manager**: `RedisCacheManager` (`RedisConfig`), JSON values, 10-minute TTL, null values not cached.
- **Query side**: `ProductQueryHandler` uses `@Cacheable` on `products` with keys `all` and `<id>` (Redis keys
  `products::all`, `products::<id>`).
- **Command side**: no `@CacheEvict`. Invalidation is event-driven (below).

## Cache Flow

1. First GET request → cache miss → query MongoDB → store in Redis
2. Subsequent GET requests → cache hit → serve from Redis (no DB query)
3. POST/PUT (write) → domain event → `CacheInvalidationEventHandler` clears the `products` cache → next GET rebuilds
   from DB

## Cache Invalidation

Invalidation is event-driven via `@EventListener` + `CacheManager.getCache("products").clear()`:

- `ProductCreatedEvent` → clears the whole `products` cache (all keys)
- `ProductUpdatedEvent` → clears the whole `products` cache
- `POST /products/cache/evict` (via the gateway) → manual eviction of all caches
- Delete: **no event is emitted, so nothing is evicted**; deleted products can still be served from cache until the TTL
  expires

> **Multi-instance**: the `@EventListener` runs in-process, but the cache lives in Redis, so clearing it on one instance
> clears the shared entries for every instance. Redis Pub/Sub is only needed if you add a local (in-memory) cache layer.
>
> **Known gaps**: `UpdateProductCommandHandler` publishes events (and evicts) before it saves the entity, so a
> concurrent
> GET can re-cache the old value; and eviction is not tied to transaction commit. See
> `docs/ARCHITECTURE.md#implementation-status--known-gaps`.
