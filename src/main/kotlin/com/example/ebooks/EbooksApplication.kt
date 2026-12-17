package com.example.ebooks

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class EbooksApplication

fun main(args: Array<String>) {
	runApplication<EbooksApplication>(*args)
}
