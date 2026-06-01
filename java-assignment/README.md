# Fulfilment Warehouse Monolith — Java Assignment

> **Documentation lives in one place.** Run instructions, architecture/design, testing, and the
> known-issues list are maintained in the repository's single source of truth:
>
> ### → [../README.md](../README.md)
>
> This module-level file is intentionally a pointer so the two can never drift out of sync.

## TL;DR

```sh
# From this directory (java-assignment/)
docker compose up -d --build      # build + run app + Postgres (no local JDK needed)
./mvnw clean test                 # fast unit tests (requires JDK 17)
```

- API: <http://localhost:8080> · Swagger UI: <http://localhost:8080/q/swagger-ui/>
- Original assignment spec: [CODE_ASSIGNMENT.md](./CODE_ASSIGNMENT.md)
- Architecture-question answers: [QUESTIONS.md](./QUESTIONS.md)

For everything else, see **[../README.md](../README.md)**.
