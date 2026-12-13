package com.example.demo;

import com.example.demo.product.ProductNotFoundException;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.server.exceptions.ExceptionHandler;
import io.micronaut.validation.exceptions.ConstraintExceptionHandler;
import jakarta.inject.Singleton;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Maps exceptions to problem+json responses. */
final class GlobalExceptionHandler {

    private GlobalExceptionHandler() {
    }

    @Produces
    @Singleton
    static class NotFound implements ExceptionHandler<ProductNotFoundException, HttpResponse<Problem>> {

        @Override
        public HttpResponse<Problem> handle(HttpRequest request, ProductNotFoundException ex) {
            Problem problem = Problem.of(404, "Product not found", ex.getMessage(), request.getPath());
            return HttpResponse.<Problem>status(HttpStatus.NOT_FOUND).contentType(Problem.MEDIA_TYPE).body(problem);
        }
    }

    @Produces
    @Singleton
    @Replaces(ConstraintExceptionHandler.class)
    static class Validation implements ExceptionHandler<ConstraintViolationException, HttpResponse<Problem>> {

        @Override
        public HttpResponse<Problem> handle(HttpRequest request, ConstraintViolationException ex) {
            Map<String, String> errors = new LinkedHashMap<>();
            for (ConstraintViolation<?> v : ex.getConstraintViolations()) {
                errors.putIfAbsent(fieldName(v.getPropertyPath()), v.getMessage());
            }
            Problem problem = new Problem("about:blank", "Invalid request", 400, "Request validation failed",
                    request.getPath(), errors);
            return HttpResponse.<Problem>status(HttpStatus.BAD_REQUEST).contentType(Problem.MEDIA_TYPE).body(problem);
        }

        // Paths look like "create.request.name": report just the field
        private static String fieldName(Path path) {
            String name = null;
            for (Path.Node node : path) {
                name = node.getName();
            }
            return name;
        }
    }
}
