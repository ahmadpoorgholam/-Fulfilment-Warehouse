# Questions

Here we have 3 questions related to the code base for you to answer. It is not about right or wrong, but more about what's the reasoning behind your decisions.

1. In this code base, we have some different implementation strategies when it comes to database access layer and manipulation. If you would maintain this code base, would you refactor any of those? Why?

**Answer:**
```txt
Yes, I would refactor toward a consistent repository + port/adapter pattern for better maintainability and testability.

Current mix:
- Store: PanacheEntity active-record (static listAll/findById/persist/delete directly on the entity). Fast for simple CRUD but pollutes the model with persistence concerns and makes unit testing harder without a DB.
- Product: Injected PanacheRepository (cleaner separation than active-record).
- Warehouse: Explicit WarehouseStore port + WarehouseRepository impl that also extends PanacheRepository<DbWarehouse> (closest to hexagonal/DDD, with mapping between DbWarehouse and domain Warehouse).

Problems with the mix: inconsistent testability (some easy to mock, some not), cognitive overhead for maintainers, risk of leaking persistence details into "domain", and the active-record approach makes it tempting to call DB methods from resource layers.

Recommended end state: Standardize on the Warehouse style (ports for all aggregates, repositories as adapters, domain models free of JPA). Keep Panache for implementation speed *inside* the adapters. This also aligns nicely with the usecase/operation ports already present for warehouses. The active-record pattern (Store) is acceptable only for very simple administrative entities with almost no business logic.
```
----
2. When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded directly everything. What would be your thoughts about what are the pros and cons of each approach and what would be your choice?

**Answer:**
```txt
Contract-first (OpenAPI + generator, as done for Warehouse) vs code-first (hand-written JAX-RS for Product/Store).

Contract-first pros:
- Single source of truth (the .yaml). Clients, server, docs, and tests all derive from it.
- Catches design drift early; forces explicit versioning and error responses.
- Good for cross-team boundaries or external partners (generate clients too).

Contract-first cons:
- Generator version + config maintenance, occasional IDE friction with generated sources.
- Slightly slower iteration for tiny internal changes.
- Can produce "ugly" or over-annotated code if the spec is not perfect (see the id vs businessUnitCode ambiguity in the current warehouse-openapi.yaml).

Code-first (hand JAX-RS) pros:
- Zero generator overhead, maximum control and speed for simple internal CRUD.
- Natural to evolve while coding.

Code-first cons:
- No enforceable spec → easy for implementation and "what the client expects" to diverge.
- Documentation lives only in code or must be maintained separately.
- Harder onboarding for consumers (no machine-readable contract).

My choice for this codebase: Keep (and improve) the generator approach for Warehouse and any new significant resources. For the tiny Product/Store endpoints, hand-written is acceptable today, but I would still write (or generate) an OpenAPI spec retrospectively and add contract tests so the two styles don't drift further. In a greenfield service I would default to spec-first with the Quarkus OpenAPI generator.
```
----
3. Given the need to balance thorough testing with time and resource constraints, how would you prioritize and implement tests for this project? Which types of tests would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
```txt
Prioritization (highest first):

1. Integration / contract tests for the public endpoints (already started with @QuarkusTest + RestAssured in ProductEndpointTest and WarehouseEndpointIT). These give the highest ROI because they exercise the full stack (JAX-RS → usecase → repository → DB) and protect the API contract that callers depend on. Focus on happy paths + the key business rule violations (duplicate BUC, bad location, capacity exceeded, stock mismatch on replace, archive of non-existent, etc.).

2. Unit tests for the domain usecases (Create/Replace/ArchiveWarehouseUseCase). These are pure logic (validations, count/capacity math, replace orchestration) and can be tested fast with mocked WarehouseStore + LocationResolver. High value because the replace logic is the most complex and error-prone part of the domain.

3. Adapter tests (e.g. WarehouseRepository behavior with real or embedded DB) only for the trickier queries (active-only filtering, history via archivedAt).

4. Lightweight component or slice tests if needed. Avoid classic "test every getter" or 100% line coverage for boilerplate.

Sustaining effectiveness over time:
- Make the expensive integration tests the gate in CI (they are fast enough with Quarkus devservices).
- Require new business logic (especially in usecases) to come with a unit test in the same PR.
- Use mutation testing (pitest) or simple "test the gap" reviews rather than chasing a coverage %.
- Keep tests readable and fast; delete low-value tests ruthlessly.
- Document the testing strategy in a short TESTING.md so future contributors know where to add coverage.

This approach delivered working, valuable tests for the assignment without spending disproportionate time on low-risk areas. The three new usecase unit tests I added are a good example — they protect the most complex business rules with fast, deterministic tests instead of relying only on slow end-to-end tests.
```