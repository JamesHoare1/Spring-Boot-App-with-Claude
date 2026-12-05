package com.example.demo.product

import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size
import java.math.BigDecimal

/**
 * Fields are nullable so a missing value reaches Bean Validation and is reported
 * in the 400 ProblemDetail, instead of failing JSON deserialization.
 */
data class ProductRequest(
    @field:NotBlank @field:Size(max = 200)
    val name: String? = null,

    val description: String? = null,

    @field:NotNull @field:Positive @field:Digits(integer = 10, fraction = 2)
    val price: BigDecimal? = null,
)
