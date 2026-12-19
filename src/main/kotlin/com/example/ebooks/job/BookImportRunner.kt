package com.example.ebooks.job

import com.example.ebooks.service.BookImportService
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

/**
 * Command-line entry point for the catalog import. Only exists under the "import" profile,
 * so the normal API never runs it. Runs once and exits (no web server in this profile).
 *
 *   --limit=40         max books per category (default 40)
 *   --category=science import only this category
 *   --fresh            re-download the catalog CSV
 */
@Component
@Profile("import")
class BookImportRunner(private val importer: BookImportService) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        val limit = args.getOptionValues("limit")?.firstOrNull()?.toIntOrNull() ?: 40
        val category = args.getOptionValues("category")?.firstOrNull()
        importer.importBooks(limit, category, fresh = args.containsOption("fresh"))
    }
}
