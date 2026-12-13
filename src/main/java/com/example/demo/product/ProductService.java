package com.example.demo.product;

import io.micronaut.data.model.Sort;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import java.util.List;

@Singleton
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<ProductResponse> findAll() {
        return repository.findAll(Sort.of(Sort.Order.asc("id"))).stream().map(ProductResponse::from).toList();
    }

    public ProductResponse findById(long id) {
        return ProductResponse.from(load(id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product saved = repository.save(new Product(request.name(), request.description(), request.price()));
        return ProductResponse.from(saved);
    }

    @Transactional
    public ProductResponse update(long id, ProductRequest request) {
        Product product = load(id);
        product.update(request.name(), request.description(), request.price());
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(long id) {
        repository.delete(load(id));
    }

    private Product load(long id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }
}
