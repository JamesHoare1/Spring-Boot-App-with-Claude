package com.example.demo;

import static org.assertj.core.api.Assertions.assertThat;

import io.micronaut.core.type.Argument;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.runtime.EmbeddedApplication;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

@MicronautTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DemoAppApplicationTests implements TestcontainersConfiguration {

    @Inject
    EmbeddedApplication<?> application;

    @Inject
    @Client("/")
    HttpClient client;

    @Test
    void contextLoads() {
        assertThat(application.isRunning()).isTrue();
    }

    @Test
    void healthEndpointIsUp() {
        Map<String, Object> health = client.toBlocking()
                .retrieve(HttpRequest.GET("/actuator/health"), Argument.mapOf(String.class, Object.class));
        assertThat(health).containsEntry("status", "UP");
    }
}
