# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Micronaut REST API (Product CRUD) on PostgreSQL, built with Maven.

## Commands

```sh
docker compose up -d                                  # start Postgres (Micronaut doesn't start compose.yaml itself)
./mvnw mn:run                                         # run locally on :8080
./mvnw verify                                         # build + all tests (Testcontainers needs Docker); CI runs this
./mvnw test -Dtest='ProductControllerTests'           # one test class
./mvnw test -Dtest='ProductControllerTests#createsProduct'   # one test method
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

Request flow: `ProductController` → `ProductService` → `ProductRepository` → PostgreSQL.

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
- **Config.** `application.yml` defaults match `compose.yaml`; `DATASOURCE_URL`,
  `DATASOURCE_USERNAME` and `DATASOURCE_PASSWORD` override them. Health is at `/actuator/health`.

## Testing

- Tests run against a real PostgreSQL from Testcontainers, never mocks or H2. A test class gets it
  by implementing `TestcontainersConfiguration` with `@TestInstance(PER_CLASS)`; the container
  is a static field on that interface, so one container is shared by the whole run.
- Tests that call the API use `@MicronautTest(transactional = false)` so requests, which run on
  server threads, see committed data.
- **Playwright** is the tool for automated end-to-end and API testing (Playwright for Java under
  JUnit 5; see `ProductApiPlaywrightTests`). It calls the real app on its random port via
  `EmbeddedServer`. API-only tests set `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1`; browser UI tests will
  need browsers installed locally and a CI step to install them.
- `ProductControllerTests` (Micronaut `HttpClient`) are the fast API-level checks.

## Version requirements

Always use the **latest stable (GA) release** of each of these. Before adding or upgrading
dependencies, check for a newer GA release and move to it rather than pinning an older one.
Never use milestones, release candidates or snapshots.

| Component   | Currently | Where it is set                                                                         |
|-------------|-----------|-----------------------------------------------------------------------------------------|
| Java        | 27        | `jdk.version` and `release.version` in `pom.xml`, `java-version` in `.github/workflows/ci.yml` |
| Micronaut   | 5.2.10    | `micronaut-parent` version in `pom.xml`                                                 |
| PostgreSQL  | 19        | `compose.yaml` image, `TestcontainersConfiguration` image                               |
| Playwright  | 1.65.2    | `playwright.version` in `pom.xml`                                                       |

Use the `upgrade-stack` skill (`.claude/skills/upgrade-stack/`) for upgrades: it checks the
registries, lists every place a version is set (including this table and `README.md`), and
covers the local-database step for PostgreSQL major upgrades.

- Let the Micronaut parent (platform BOM) manage dependency versions; don't override a managed
  version unless the newer one is required.

## History

- Language is **Java**; a Kotlin rewrite was tried and reverted.
- Framework is **Micronaut**, migrated from Spring Boot.
