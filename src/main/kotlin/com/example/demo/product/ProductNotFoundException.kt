package com.example.demo.product

class ProductNotFoundException(id: Long) : RuntimeException("Product $id does not exist")
