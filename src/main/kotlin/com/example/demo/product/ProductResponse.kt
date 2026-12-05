package com.example.demo.product

import java.math.BigDecimal
import java.time.OffsetDateTime

data class ProductResponse(
    val id: Long?,
    val name: String,
    val description: String?,
    val price: BigDecimal,
    val createdAt: OffsetDateTime,
) {
    companion object {
        fun from(p: Product) = ProductResponse(p.id, p.name, p.description, p.price, p.createdAt)
    }
}
