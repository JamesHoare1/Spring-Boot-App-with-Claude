package com.example.demo.product;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@Serdeable
@Introspected
public record ProductRequest(
        @NotBlank @Size(max = 200) String name,
        String description,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal price) {
}
