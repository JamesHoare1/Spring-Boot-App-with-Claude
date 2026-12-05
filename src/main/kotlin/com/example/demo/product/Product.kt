package com.example.demo.product

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import java.math.BigDecimal
import java.time.OffsetDateTime

@Entity
class Product(
    @Column(nullable = false, length = 200)
    var name: String,

    var description: String?,

    @Column(nullable = false, precision = 12, scale = 2)
    var price: BigDecimal,
) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: OffsetDateTime = OffsetDateTime.now()

    fun update(name: String, description: String?, price: BigDecimal) {
        this.name = name
        this.description = description
        this.price = price
    }
}
