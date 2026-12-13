package com.example.demo.product;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;

@Controller("/api/products")
@ExecuteOn(TaskExecutors.BLOCKING) // JPA is blocking: keep it off the Netty event loop
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @Get
    public List<ProductResponse> list() {
        return service.findAll();
    }

    @Get("/{id}")
    public ProductResponse get(long id) {
        return service.findById(id);
    }

    @Post
    public HttpResponse<ProductResponse> create(@Valid @Body ProductRequest request) {
        ProductResponse created = service.create(request);
        return HttpResponse.created(created, URI.create("/api/products/" + created.id()));
    }

    @Put("/{id}")
    public ProductResponse update(long id, @Valid @Body ProductRequest request) {
        return service.update(id, request);
    }

    @Delete("/{id}")
    public HttpResponse<Void> delete(long id) {
        service.delete(id);
        return HttpResponse.noContent();
    }
}
