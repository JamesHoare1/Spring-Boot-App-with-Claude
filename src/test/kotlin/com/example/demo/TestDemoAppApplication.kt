package com.example.demo

import org.springframework.boot.fromApplication
import org.springframework.boot.with

fun main(args: Array<String>) {
    fromApplication<DemoAppApplication>().with(TestcontainersConfiguration::class).run(*args)
}
