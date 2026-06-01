# Fulfilment Warehouse Monolith — Code Assignment Solution

> **This README is the single source of truth** for this repository: what it is, how to run
> it, how it is designed, and how it is tested. Every other document is an assignment artifact
> (the original brief, the questionnaire, the case study) and is linked from the
> [Documentation index](#documentation-index) below. Run and design instructions live **only**
> here — the module-level `java-assignment/README.md` intentionally just points back here so the
> two can never drift.

A simplified **warehouse colocation management system**: it manages the creation and lifecycle
of `Location`, `Store`, `Warehouse`, and `Product` entities and the relationships between them
(including the special **Warehouse "replace"** operation and the **fulfillment** associations).
All implementation lives in [`java-assignment/`](./java-assignment).

---

## Documentation index

| Document | Purpose |
|---|---|
| **README.md** (this file) | Single source of truth: run, design, testing |
| [case-study/BRIEFING.md](./case-study/BRIEFING.md) | Domain overview: entities, business rules, the "replace" concept |
| [java-assignment/CODE_ASSIGNMENT.md](./java-assignment/CODE_ASSIGNMENT.md) | Original assignment specification (the tasks) |
| [java-assignment/QUESTIONS.md](./java-assignment/QUESTIONS.md) | Answers to the three architecture questions |
| [case-study/CASE_STUDY.md](./case-study/CASE_STUDY.md) | Cost-control case-study scenarios and discussion |
| [java-assignment/README.md](./java-assignment/README.md) | Pointer back to this file |

---

## Quick start

Everything runs from the [`java-assignment/`](./java-assignment) directory.

### Option A — Docker (recommended, no local JDK required)

The `Dockerfile.jvm` is a multi-stage build that compiles the app with Maven **inside** the
image, so you do not need a JDK installed locally. This brings up PostgreSQL **and** the app:

```sh
cd java-assignment
docker compose up -d --build      # build (inside Docker) + start Postgres + app
```

Then:

- API base: <http://localhost:8080>
- Swagger UI: <http://localhost:8080/q/swagger-ui/>
- OpenAPI document: <http://localhost:8080/q/openapi>

Tear down:

```sh
docker compose down               # stop, keep the database volume
docker compose down -v            # stop and wipe the database volume
```

> The app starts with `drop-and-create` + [`import.sql`](./java-assignment/src/main/resources/import.sql),
> so every restart resets to the seed data (3 stores, 3 products, 3 active warehouses).

### Option B — Maven (requires JDK 17)

```sh
cd java-assignment
./mvnw clean test                 # fast unit tests, no database
./mvnw clean verify               # unit tests + JaCoCo coverage gate (60% instr / 50% branch)
./mvnw quarkus:dev                # live-reload dev mode
```

You only need Postgres for the database-backed tests below; `docker compose up -d db` starts it.

---

## Architecture & design

The codebase deliberately keeps **different persistence styles for different aggregates**, matching
each aggregate's complexity rather than forcing one pattern everywhere (the reasoning is expanded
in [QUESTIONS.md](./java-assignment/QUESTIONS.md)):

- **Warehouse — full hexagonal / ports & adapters.** This is the most complex and business-critical
  area (the "replace" operation), so its domain logic is isolated behind ports and exercised by
  use cases, free of persistence concerns.
  - **Domain:** [`warehouses/domain`](./java-assignment/src/main/java/com/fulfilment/application/monolith/warehouses/domain) — `models`, `ports`, `rules`, `usecases`, `exceptions`.
  - **Use cases:** `CreateWarehouseUseCase`, `ReplaceWarehouseUseCase`, `ArchiveWarehouseUseCase` hold all validation and orchestration.
  - **Adapters:** REST (contract-first, generated from [warehouse-openapi.yaml](./java-assignment/src/main/resources/openapi/warehouse-openapi.yaml)), database (`WarehouseRepository` implementing the `WarehouseStore` port), time (`TimeProvider`).
- **Product & Store — repository pattern.** `ProductRepository` / `StoreRepository` (Panache
  repositories) keep persistence out of the resources while staying lightweight for simple CRUD.
- **Fulfillment (bonus) — service + pure rules.** A `FulfillmentAssignmentService` orchestrates
  persistence and existence checks; all cardinality logic lives in the side-effect-free
  `FulfillmentRules` so it is unit-testable in isolation.

### Key design decisions

- **The "replace" operation is atomic.** `ReplaceWarehouseUseCase` archives the old warehouse and
  creates the new one **under the same Business Unit Code** inside a single transaction (archive
  first to free the location's capacity/count, then create). The old record is **soft-deleted**
  (`archivedAt`) so cost/area history is preserved — see case-study Scenario 5.
- **Soft-delete is the source of truth for "active".** `WarehouseRepository` filters
  `archivedAt is null` everywhere, so one Business Unit Code can have one active record plus any
  number of archived ones.
- **Legacy sync happens only after commit.** `StoreResource` persists in a `REQUIRES_NEW`
  transaction and notifies `LegacyStoreManagerGateway` **after** that commit, so the downstream
  legacy system never sees uncommitted data. (A legacy-call failure therefore does **not** roll
  back the committed store — verified by `StoreResourceTest`.)
- **Status codes come from typed exceptions, not string matching.** Use cases throw
  `WarehouseNotFoundException` for "not found" (→ 404) and `IllegalArgumentException` for
  validation failures (→ 400).
- **One global exception mapper.** `common/RestExceptionMapper` produces a single, consistent JSON
  error shape (`{exceptionType, code, error}`) for every resource.
- **Time is injected.** All timestamping goes through the `TimeProvider` port, so date rules are
  deterministically testable (`FixedTimeProvider`).

### Fulfillment constraints (bonus)

Enforced by `FulfillmentRules` + `FulfillmentAssignmentService`:

1. A `Product` can be fulfilled by at most **2** different `Warehouses` per `Store`.
2. A `Store` can be fulfilled by at most **3** distinct `Warehouses`.
3. A `Warehouse` can handle at most **5** distinct `Product` types.

API (under `store/{storeId}/fulfillments`): `POST` to assign, `GET` to list, `DELETE` to remove.

---

## Testing

The suite is split so the fast path needs no infrastructure and the thorough path runs in CI.

| Layer | Where | Needs | What it covers |
|---|---|---|---|
| **Domain unit tests** | `…/usecases/*Test`, `…/rules/*Test`, `…/fulfillment/FulfillmentRulesTest`, `…/FulfillmentAssignmentServiceTest`, `…/database/DbWarehouseMapperTest` | nothing (Mockito) | Validation rules, replace ordering (archive→create) + BUC reuse, date boundaries, cardinality limits, mapper round-trip / `createdAt` preservation |
| **Repository tests** | `…/database/WarehouseRepositoryTest` | DB (`@QuarkusTest` + `@TestTransaction`) | Active-only filtering, `createdAt` preserved on update, archive removes from active queries |
| **Endpoint / integration tests** | `…/restapi/WarehouseEndpointIT`, `…/fulfillment/FulfillmentEndpointIT`, `…/products/ProductEndpointTest`, `…/stores/StoreResourceTest` | DB / Docker | Happy paths + every negative path (404/400/409), fulfillment cardinality rejection, post-commit legacy-sync guarantee |

```sh
./mvnw clean test                       # unit tests only (fast, no DB)
./mvnw clean verify                     # unit tests + JaCoCo coverage gate
./mvnw verify -Pintegration-test        # packaged-app integration tests (needs Docker)
```

- Coverage report: `java-assignment/target/site/jacoco/index.html`.
- The coverage gate measures hand-written code only — generated OpenAPI sources
  (`com/warehouse/api/**`) are excluded.
- Integration tests are designed to be **order-independent**: each test creates its own
  store / warehouse / product and asserts only on entities it owns.

### CI

[`.github/workflows/ci.yml`](./.github/workflows/ci.yml) runs on every push / PR in three stages:
**pre-commit** → **build + unit tests + coverage** → **packaged integration tests**, uploading the
JaCoCo report as an artifact.

---

## Known issues / follow-ups

- **`POST /warehouse` returns `200`, not `201`.** The OpenAPI spec documents `201`, but the
  generated contract method returns the bean directly, so JAX-RS responds `200`. Aligning the
  implementation to the contract (`@ResponseStatus(201)` / `RestResponse`) is a one-line change
  but a behavior change, so it is left as a deliberate follow-up. (`Store`/`Product`/`Fulfillment`
  POSTs correctly return `201`.)

---

## Tech stack

Quarkus 3.13 • Hibernate ORM with Panache • RESTEasy / JAX-RS • PostgreSQL •
SmallRye OpenAPI (Swagger UI) + contract-first OpenAPI generator • JaCoCo • Docker •
GitHub Actions • JUnit 5 • Mockito • REST Assured.
