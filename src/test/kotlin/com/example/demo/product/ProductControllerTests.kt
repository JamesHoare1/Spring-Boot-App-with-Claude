package com.example.demo.product

import com.example.demo.TestcontainersConfiguration
import com.jayway.jsonpath.JsonPath
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
class ProductControllerTests(
    @Autowired val mvc: MockMvc,
    @Autowired val repository: ProductRepository,
) {

    @BeforeEach
    fun clean() {
        repository.deleteAll()
    }

    private fun create(name: String, price: String): Long {
        val body = mvc.post("/api/products") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"$name","description":"desc","price":$price}"""
        }.andExpect {
            status { isCreated() }
        }.andReturn().response.contentAsString
        return JsonPath.read<Number>(body, "$.id").toLong()
    }

    @Test
    fun createsProduct() {
        mvc.post("/api/products") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"Pen","description":"Blue ink","price":1.50}"""
        }.andExpect {
            status { isCreated() }
            header { exists("Location") }
            jsonPath("$.id") { isNumber() }
            jsonPath("$.name") { value("Pen") }
            jsonPath("$.price") { value(1.50) }
            jsonPath("$.createdAt") { exists() }
        }
    }

    @Test
    fun getsAndListsProducts() {
        val id = create("Pen", "1.50")
        create("Pad", "3.00")

        mvc.get("/api/products/{id}", id).andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Pen") }
        }

        mvc.get("/api/products").andExpect {
            status { isOk() }
            jsonPath("$", hasSize<Any>(2))
        }
    }

    @Test
    fun updatesProduct() {
        val id = create("Pen", "1.50")

        mvc.put("/api/products/{id}", id) {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"Gel Pen","description":"Black","price":2.25}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Gel Pen") }
            jsonPath("$.price") { value(2.25) }
        }
    }

    @Test
    fun deletesProduct() {
        val id = create("Pen", "1.50")

        mvc.delete("/api/products/{id}", id).andExpect { status { isNoContent() } }
        mvc.get("/api/products/{id}", id).andExpect { status { isNotFound() } }
    }

    @Test
    fun returns404ProblemForMissingProduct() {
        mvc.get("/api/products/{id}", 999_999).andExpect {
            status { isNotFound() }
            jsonPath("$.title") { value("Product not found") }
            jsonPath("$.status") { value(404) }
        }
    }

    @Test
    fun returns400ProblemForInvalidRequest() {
        mvc.post("/api/products") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"","price":-1}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors.name") { exists() }
            jsonPath("$.errors.price") { exists() }
        }
    }
}
