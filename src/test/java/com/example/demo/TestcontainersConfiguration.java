package com.example.demo;

import io.micronaut.test.support.TestPropertyProvider;
import java.util.Map;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Points tests at a PostgreSQL started by Testcontainers. Test classes implement this
 * (with {@code @TestInstance(PER_CLASS)}); one container is shared by the whole test run.
 */
public interface TestcontainersConfiguration extends TestPropertyProvider {

    PostgreSQLContainer POSTGRES = Postgres.start();

    @Override
    default Map<String, String> getProperties() {
        return Map.of(
                "datasources.default.url", POSTGRES.getJdbcUrl(),
                "datasources.default.username", POSTGRES.getUsername(),
                "datasources.default.password", POSTGRES.getPassword());
    }

    final class Postgres {
        private Postgres() {
        }

        static PostgreSQLContainer start() {
            PostgreSQLContainer container = new PostgreSQLContainer(DockerImageName.parse("postgres:19"));
            container.start(); // stopped by Testcontainers' Ryuk when the JVM exits
            return container;
        }
    }
}
