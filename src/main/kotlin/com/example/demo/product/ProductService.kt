package com.example.demo.product

import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class ProductService(private val repository: ProductRepository) {

    fun findAll(): List<ProductResponse> =
        repository.findAll(Sort.by("id")).map(ProductResponse::from)

    fun findById(id: Long): ProductResponse = ProductResponse.from(load(id))

    // name and price are non-null here: the controller validates the request with @Valid
    @Transactional
    fun create(request: ProductRequest): ProductResponse {
        val saved = repository.save(Product(request.name!!, request.description, request.price!!))
        return ProductResponse.from(saved)
    }

    @Transactional
    fun update(id: Long, request: ProductRequest): ProductResponse {
        val product = load(id)
        product.update(request.name!!, request.description, request.price!!)
        return ProductResponse.from(product)
    }

    @Transactional
    fun delete(id: Long) = repository.delete(load(id))

    private fun load(id: Long): Product =
        repository.findByIdOrNull(id) ?: throw ProductNotFoundException(id)
}
