# demo-app

Micronaut REST API (Product CRUD) on PostgreSQL, built with Maven.

## Version requirements

Always use the **latest stable (GA) release** of each of these. Before adding or upgrading
dependencies, check for a newer GA release and move to it rather than pinning an older one.
Never use milestones, release candidates or snapshots.

| Component   | Requirement     | Currently       | Where it is set                                                     |
|-------------|-----------------|-----------------|---------------------------------------------------------------------|
| Java        | Latest GA JDK   | 27              | `jdk.version` and `release.version` in `pom.xml`, `java-version` in `.github/workflows/ci.yml` |
| Micronaut   | Latest GA       | 5.2.10          | `micronaut-parent` version in `pom.xml`                             |
| PostgreSQL  | Latest major    | 19              | `compose.yaml` image, `TestcontainersConfiguration` image           |
| Playwright  | Latest          | 1.65.2          | `playwright.version` in `pom.xml`                                   |

When upgrading one of these, update **every** place listed for it so local runs, tests and CI
stay on the same version, and update the stack line in `README.md`.

- Let the Micronaut parent (platform BOM) manage dependency versions; don't override a managed
  version unless the newer one is required.
- Flyway migrations must run on the current PostgreSQL version (`flyway-database-postgresql`).

## Testing

- **Playwright** is the tool for automated end-to-end and API testing. Use Playwright for Java
  (`com.microsoft.playwright:playwright`, kept on the latest version via `playwright.version`
  in `pom.xml`) so tests run under JUnit 5 with `./mvnw verify`. See `ProductApiPlaywrightTests`
  for the pattern. API-only tests set `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1` so no browsers are
  downloaded; browser UI tests will need them installed (locally and in CI).
- Playwright tests run against the real app on a random port (`@MicronautTest` + `EmbeddedServer`),
  backed by the Testcontainers PostgreSQL, not mocks or H2. Test classes get the database by
  implementing `TestcontainersConfiguration` with `@TestInstance(PER_CLASS)`.
- Tests that call the API use `@MicronautTest(transactional = false)` so requests see committed data.
- `ProductControllerTests` (Micronaut `HttpClient`) stay as fast API-level checks.
- Every change must pass `./mvnw verify` before it is committed.

## Commands

```sh
docker compose up -d     # start Postgres (Micronaut doesn't start compose.yaml itself)
./mvnw mn:run            # run locally on :8080
./mvnw verify            # build + all tests (Testcontainers needs Docker)
```

Local environment (macOS, Colima): Java isn't on the default PATH and Docker runs in Colima, so
set these before running Maven:

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk
export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

## Conventions

- Language is **Java**; a Kotlin rewrite was tried and reverted.
- Framework is **Micronaut** (migrated from Spring Boot). Dependency injection, JSON
  (`@Serdeable`), validation (`@Introspected`) and repositories are generated at compile time
  by the annotation processors in `pom.xml`: a new DTO needs `@Serdeable`, and `@Introspected`
  if it's validated.
- Controllers that touch the database use `@ExecuteOn(TaskExecutors.BLOCKING)`.
- Schema changes go in a new Flyway migration under `src/main/resources/db/migration/`;
  Hibernate only validates (`hbm2ddl.auto: validate`).
- Errors are returned as `application/problem+json` (`Problem`) from `GlobalExceptionHandler`.
- VS Code's Java extension compiles into the same `target/classes` as Maven. If tests fail with
  "Unresolved compilation problems", reload the Java project in the editor (or close it) and
  re-run `./mvnw clean verify`.
