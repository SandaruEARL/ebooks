package com.example.ebooks.controller

import com.example.ebooks.dto.BookPage
import com.example.ebooks.dto.BookResponse
import com.example.ebooks.dto.DownloadResponse
import com.example.ebooks.dto.toResponse
import com.example.ebooks.service.BookService
import org.springframework.core.io.FileSystemResource
import org.springframework.core.io.Resource
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.support.ServletUriComponentsBuilder
import java.nio.file.Files

@RestController
@RequestMapping("/api/v1/books")
class BookController(private val books: BookService) {

    @GetMapping
    fun list(
        @RequestParam(defaultValue = "") q: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): BookPage = books.list(q, page, size).toResponse()

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long): BookResponse = books.get(id).toResponse()

    /** Warms the server-side cache, then points the client at this server's own copy. */
    @GetMapping("/{id}/download")
    fun download(@PathVariable id: Long): DownloadResponse {
        books.prepareDownload(id)
        val url = ServletUriComponentsBuilder.fromCurrentContextPath()
            .path("/api/v1/books/{id}/file").buildAndExpand(id).toUriString()
        return DownloadResponse(url)
    }

    @GetMapping("/{id}/file")
    fun file(@PathVariable id: Long): ResponseEntity<Resource> {
        val epub = books.openEpub(id)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/epub+zip"))
            .contentLength(Files.size(epub.path))
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(epub.filename).build().toString()
            )
            .body(FileSystemResource(epub.path))
    }
}
