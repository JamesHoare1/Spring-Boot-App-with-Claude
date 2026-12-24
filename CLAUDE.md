# CLAUDE.md

## Commands

```sh
docker compose up -d                                  # start Postgres (Micronaut doesn't start compose.yaml itself)
./mvnw mn:run                                         # run locally on :8080
./mvnw verify                                         # build + all tests (Testcontainers needs Docker); CI runs this
```

There is no separate lint step. Every change must pass `./mvnw verify` before it is committed.

Local environment (macOS, Colima): Java isn't on the default PATH and Docker runs in Colima, so
set these before running Maven:

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk
export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

VS Code's Java extension compiles into the same `target/classes` as Maven. If tests fail with
"Unresolved compilation problems" (an Eclipse compiler stub, not a javac error), reload the Java
project in the editor (or close it) and re-run `./mvnw clean verify`.

## Architecture

- **Compile-time framework.** Micronaut does dependency injection, JSON (de)serialization,
  validation and repository implementations at compile time through the annotation processors
  in `pom.xml`, not by runtime reflection. A new DTO needs `@Serdeable` (plus `@Introspected` if
  it's validated), or it fails at runtime, not at compile time.
- **Layers.** The controller deals only in DTO records (`ProductRequest` in, `ProductResponse`
  out); the JPA entity `Product` never leaves the service. `ProductService` owns transactions
  (class-level `@Transactional(readOnly = true)`, `@Transactional` on writes) and the
  entity↔DTO mapping. Controllers that touch the database use `@ExecuteOn(TaskExecutors.BLOCKING)`
  so JPA calls stay off the Netty event loop.
- **Errors.** Every error body is RFC 9457 `application/problem+json`, built from the `Problem`
  record by the `ExceptionHandler`s in `GlobalExceptionHandler`. The validation handler replaces
  Micronaut's default and reports each invalid field under `errors`.
  `ProductResponse` keeps nulls (`"description": null`) because Serde omits them by default.
- **Schema.** Flyway owns the schema (`src/main/resources/db/migration/`); Hibernate only
  validates it (`hbm2ddl.auto: validate`), so every entity change needs a new migration.

Testing conventions (Testcontainers, Playwright) are in `src/test/CLAUDE.md`.

## Version requirements

Always use the **latest stable (GA) release** of Java, Micronaut, PostgreSQL and Playwright.
Before adding or upgrading dependencies, check for a newer GA release and move to it rather than
pinning an older one. Never use milestones, release candidates or snapshots.

Use the `upgrade-stack` skill (`.claude/skills/upgrade-stack/`) for upgrades: it checks the
registries, lists every place a version is set (including `README.md`), and
covers the local-database step for PostgreSQL major upgrades.

- Let the Micronaut parent (platform BOM) manage dependency versions; don't override a managed
  version unless the newer one is required.

## History

- Language is **Java**; a Kotlin rewrite was tried and reverted.
- Framework is **Micronaut**, migrated from Spring Boot.
