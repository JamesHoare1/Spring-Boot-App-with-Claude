package com.example.demo.product;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.demo.TestcontainersConfiguration;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.RequestOptions;
import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/**
 * End-to-end API tests: Playwright calls the real app over HTTP on a random port,
 * backed by the Testcontainers PostgreSQL.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProductApiPlaywrightTests {

    @LocalServerPort
    int port;

    @Autowired
    ProductRepository repository;

    Playwright playwright;
    APIRequestContext api;

    @BeforeAll
    void startPlaywright() {
        // API tests only: no browser binaries needed
        playwright = Playwright.create(new Playwright.CreateOptions()
                .setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")));
        api = playwright.request().newContext(new APIRequest.NewContextOptions()
                .setBaseURL("http://localhost:" + port)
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
        long id = ((Number) JsonPath.read(created.text(), "$.id")).longValue();
        assertThat(created.headers().get("location")).isEqualTo("/api/products/" + id);

        APIResponse fetched = api.get("/api/products/" + id);
        assertThat(fetched).isOK();
        assertThat((String) JsonPath.read(fetched.text(), "$.name")).isEqualTo("Pen");

        APIResponse updated = api.put("/api/products/" + id, RequestOptions.create()
                .setData(Map.of("name", "Gel Pen", "price", 2.25)));
        assertThat(updated).isOK();
        assertThat((String) JsonPath.read(updated.text(), "$.name")).isEqualTo("Gel Pen");
        assertThat(((Number) JsonPath.read(updated.text(), "$.price")).doubleValue()).isEqualTo(2.25);

        APIResponse list = api.get("/api/products");
        assertThat((Integer) JsonPath.read(list.text(), "$.length()")).isEqualTo(1);

        assertThat(api.delete("/api/products/" + id).status()).isEqualTo(204);

        APIResponse missing = api.get("/api/products/" + id);
        assertThat(missing.status()).isEqualTo(404);
        assertThat((String) JsonPath.read(missing.text(), "$.title")).isEqualTo("Product not found");
    }

    @Test
    void rejectsInvalidProduct() {
        APIResponse response = api.post("/api/products", RequestOptions.create()
                .setData(Map.of("name", "", "price", -1)));

        assertThat(response.status()).isEqualTo(400);
        assertThat((String) JsonPath.read(response.text(), "$.title")).isEqualTo("Invalid request");
        assertThat((String) JsonPath.read(response.text(), "$.errors.name")).isNotBlank();
        assertThat((String) JsonPath.read(response.text(), "$.errors.price")).isNotBlank();
    }
}
