package com.example.demo.product;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ProductResponse(Long id, String name, String description, BigDecimal price, OffsetDateTime createdAt) {

    static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getCreatedAt());
    }
}
