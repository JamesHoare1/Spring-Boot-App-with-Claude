package com.example.demo.product;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.demo.TestcontainersConfiguration;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.RequestOptions;
import io.micronaut.core.type.Argument;
import io.micronaut.json.JsonMapper;
import io.micronaut.runtime.server.EmbeddedServer;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * End-to-end API tests: Playwright calls the real app over HTTP on a random port,
 * backed by the Testcontainers PostgreSQL.
 */
@MicronautTest(transactional = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProductApiPlaywrightTests implements TestcontainersConfiguration {

    @Inject
    EmbeddedServer server;

    @Inject
    ProductRepository repository;

    @Inject
    JsonMapper json;

    Playwright playwright;
    APIRequestContext api;

    @BeforeAll
    void startPlaywright() {
        // API tests only: no browser binaries needed
        playwright = Playwright.create(new Playwright.CreateOptions()
                .setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")));
        api = playwright.request().newContext(new APIRequest.NewContextOptions()
                .setBaseURL(server.getURL().toString())
                .setExtraHTTPHeaders(Map.of("Accept", "application/json")));
    }

    @AfterAll
    void stopPlaywright() {
        if (api != null) api.dispose();
        if (playwright != null) playwright.close();
    }

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productLifecycle() {
        APIResponse created = api.post("/api/products", RequestOptions.create()
                .setData(Map.of("name", "Pen", "description", "Blue ink", "price", 1.50)));
        assertThat(created).isOK();
        assertThat(created.status()).isEqualTo(201);
        long id = ((Number) read(created, "id")).longValue();
        assertThat(created.headers().get("location")).isEqualTo("/api/products/" + id);

        APIResponse fetched = api.get("/api/products/" + id);
        assertThat(fetched).isOK();
        assertThat((String) read(fetched, "name")).isEqualTo("Pen");

        APIResponse updated = api.put("/api/products/" + id, RequestOptions.create()
                .setData(Map.of("name", "Gel Pen", "price", 2.25)));
        assertThat(updated).isOK();
        assertThat((String) read(updated, "name")).isEqualTo("Gel Pen");
        assertThat(((Number) read(updated, "price")).doubleValue()).isEqualTo(2.25);

        APIResponse list = api.get("/api/products");
        assertThat(readList(list)).hasSize(1);

        assertThat(api.delete("/api/products/" + id).status()).isEqualTo(204);

        APIResponse missing = api.get("/api/products/" + id);
        assertThat(missing.status()).isEqualTo(404);
        assertThat((String) read(missing, "title")).isEqualTo("Product not found");
    }

    @Test
    void rejectsInvalidProduct() {
        APIResponse response = api.post("/api/products", RequestOptions.create()
                .setData(Map.of("name", "", "price", -1)));

        assertThat(response.status()).isEqualTo(400);
        assertThat((String) read(response, "title")).isEqualTo("Invalid request");
        assertThat((String) read(response, "errors.name")).isNotBlank();
        assertThat((String) read(response, "errors.price")).isNotBlank();
    }

    /** Reads a dotted path such as "errors.name" from a JSON object response. */
    private Object read(APIResponse response, String path) {
        Object node = readJson(response, Argument.mapOf(String.class, Object.class));
        for (String key : path.split("\\.")) {
            node = ((Map<?, ?>) node).get(key);
        }
        return node;
    }

    private List<?> readList(APIResponse response) {
        return readJson(response, Argument.listOf(Object.class));
    }

    private <T> T readJson(APIResponse response, Argument<T> type) {
        try {
            return json.readValue(response.body(), type);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
