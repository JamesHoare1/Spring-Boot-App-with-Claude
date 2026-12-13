package com.example.demo.product;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.micronaut.serde.annotation.Serdeable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

// ALWAYS: Micronaut Serde omits nulls by default; clients expect "description": null
@Serdeable
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ProductResponse(Long id, String name, String description, BigDecimal price, OffsetDateTime createdAt) {

    static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getCreatedAt());
    }
}
