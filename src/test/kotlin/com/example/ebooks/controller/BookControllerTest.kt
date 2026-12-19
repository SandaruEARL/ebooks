package com.example.ebooks.controller

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext

// Uses the local database and the three seeded books
@SpringBootTest
class BookControllerTest {

	@Autowired
	lateinit var context: WebApplicationContext

	lateinit var mvc: MockMvc

	@BeforeEach
	fun setUp() {
		mvc = MockMvcBuilders.webAppContextSetup(context).build()
	}

	@Test
	fun `lists books sorted by title`() {
		mvc.get("/api/v1/books").andExpect {
			status { isOk() }
			jsonPath("$.totalItems") { value(3) }
			jsonPath("$.items[0].title") { value("Dracula") }
		}
	}

	@Test
	fun `searches by author ignoring case`() {
		mvc.get("/api/v1/books?q=AUSTEN").andExpect {
			status { isOk() }
			jsonPath("$.totalItems") { value(1) }
			jsonPath("$.items[0].title") { value("Pride and Prejudice") }
		}
	}

	@Test
	fun `limits page size to 100`() {
		mvc.get("/api/v1/books?size=500").andExpect {
			status { isOk() }
			jsonPath("$.size") { value(100) }
		}
	}

	@Test
	fun `returns one book`() {
		mvc.get("/api/v1/books/1").andExpect {
			status { isOk() }
			jsonPath("$.author") { value("Jane Austen") }
		}
	}

	@Test
	fun `returns 404 for a missing book`() {
		mvc.get("/api/v1/books/999").andExpect {
			status { isNotFound() }
		}
	}
}