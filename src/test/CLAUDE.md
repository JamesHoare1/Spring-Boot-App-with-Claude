# Testing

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
