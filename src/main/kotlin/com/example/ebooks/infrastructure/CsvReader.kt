package com.example.ebooks.infrastructure

import java.io.BufferedReader
import java.io.Reader

/**
 * Streams CSV records (RFC 4180): quoted fields may contain commas, doubled quotes and newlines.
 * Lenient like the old Go importer: a stray quote inside a field is kept as a literal quote.
 */
fun Reader.csvRecords(): Sequence<List<String>> = sequence {
    val reader = if (this@csvRecords is BufferedReader) this@csvRecords else BufferedReader(this@csvRecords)
    var next = reader.read()
    val field = StringBuilder()
    var record = ArrayList<String>()
    var inQuotes = false

    while (next != -1) {
        val c = next.toChar()
        next = reader.read()
        if (inQuotes) {
            if (c != '"') {
                field.append(c)
            } else if (next == '"'.code) {
                field.append('"')
                next = reader.read()
            } else if (next == -1 || next == ','.code || next == '\n'.code || next == '\r'.code) {
                inQuotes = false
            } else {
                field.append('"') // stray quote inside a quoted field
            }
        } else {
            when (c) {
                '"' -> if (field.isEmpty()) inQuotes = true else field.append(c)
                ',' -> { record.add(field.toString()); field.setLength(0) }
                '\r' -> Unit
                '\n' -> {
                    record.add(field.toString()); field.setLength(0)
                    yield(record)
                    record = ArrayList()
                }
                else -> field.append(c)
            }
        }
    }
    if (field.isNotEmpty() || record.isNotEmpty()) {
        record.add(field.toString())
        yield(record)
    }
}
