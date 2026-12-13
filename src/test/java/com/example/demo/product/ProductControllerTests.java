package com.example.demo.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.demo.TestcontainersConfiguration;
import io.micronaut.core.type.Argument;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.BlockingHttpClient;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

// transactional = false: requests run on server threads and must see committed data
@MicronautTest(transactional = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProductControllerTests implements TestcontainersConfiguration {

    static final Argument<Map<String, Object>> JSON = Argument.mapOf(String.class, Object.class);

    @Inject
    @Client("/")
    HttpClient httpClient;

    @Inject
    ProductRepository repository;

    BlockingHttpClient client;

    @BeforeEach
    void clean() {
        client = httpClient.toBlocking();
        repository.deleteAll();
    }

    private HttpResponse<Map<String, Object>> post(String json) {
        return client.exchange(HttpRequest.POST("/api/products", json).contentType(MediaType.APPLICATION_JSON), JSON);
    }

    private long create(String name, String price) {
        HttpResponse<Map<String, Object>> response = post("""
                {"name":"%s","description":"desc","price":%s}""".formatted(name, price));
        assertThat(response.code()).isEqualTo(HttpStatus.CREATED.getCode());
        return ((Number) response.body().get("id")).longValue();
    }

    private Map<String, Object> errorBody(HttpClientResponseException e) {
        return e.getResponse().getBody(JSON).orElseThrow();
    }

    @Test
    void createsProduct() {
        HttpResponse<Map<String, Object>> response = post("""
                {"name":"Pen","description":"Blue ink","price":1.50}""");

        assertThat(response.code()).isEqualTo(HttpStatus.CREATED.getCode());
        assertThat(response.header("Location")).isNotNull();
        Map<String, Object> body = response.body();
        assertThat(body.get("id")).isInstanceOf(Number.class);
        assertThat(body).containsEntry("name", "Pen");
        assertThat(((Number) body.get("price")).doubleValue()).isEqualTo(1.50);
        assertThat(body).containsKey("createdAt");
    }

    @Test
    void getsAndListsProducts() {
        long id = create("Pen", "1.50");
        create("Pad", "3.00");

        assertThat(client.retrieve(HttpRequest.GET("/api/products/" + id), JSON)).containsEntry("name", "Pen");
        assertThat(client.retrieve(HttpRequest.GET("/api/products"), Argument.listOf(JSON))).hasSize(2);
    }

    @Test
    void returnsNullDescriptionAsNull() {
        HttpResponse<Map<String, Object>> response = post("""
                {"name":"Pen","price":1.50}""");

        assertThat(response.body()).containsEntry("description", null);
    }

    @Test
    void updatesProduct() {
        long id = create("Pen", "1.50");

        HttpResponse<Map<String, Object>> response = client.exchange(HttpRequest.PUT("/api/products/" + id, """
                {"name":"Gel Pen","description":"Black","price":2.25}""").contentType(MediaType.APPLICATION_JSON), JSON);

        assertThat(response.code()).isEqualTo(HttpStatus.OK.getCode());
        assertThat(response.body()).containsEntry("name", "Gel Pen");
        assertThat(((Number) response.body().get("price")).doubleValue()).isEqualTo(2.25);
    }

    @Test
    void deletesProduct() {
        long id = create("Pen", "1.50");

        assertThat(client.exchange(HttpRequest.DELETE("/api/products/" + id)).code()).isEqualTo(HttpStatus.NO_CONTENT.getCode());
        HttpClientResponseException e = assertThrows(HttpClientResponseException.class,
                () -> client.exchange(HttpRequest.GET("/api/products/" + id)));
        assertThat(e.getStatus().getCode()).isEqualTo(HttpStatus.NOT_FOUND.getCode());
    }

    @Test
    void returns404ProblemForMissingProduct() {
        HttpClientResponseException e = assertThrows(HttpClientResponseException.class,
                () -> client.exchange(HttpRequest.GET("/api/products/999999"), JSON));

        assertThat(e.getStatus().getCode()).isEqualTo(HttpStatus.NOT_FOUND.getCode());
        assertThat(errorBody(e)).containsEntry("title", "Product not found").containsEntry("status", 404);
    }

    @Test
    void returns400ProblemForInvalidRequest() {
        HttpClientResponseException e = assertThrows(HttpClientResponseException.class,
                () -> post("""
                        {"name":"","price":-1}"""));

        assertThat(e.getStatus().getCode()).isEqualTo(HttpStatus.BAD_REQUEST.getCode());
        @SuppressWarnings("unchecked")
        Map<String, Object> errors = (Map<String, Object>) errorBody(e).get("errors");
        assertThat(errors).containsKeys("name", "price");
    }
}
