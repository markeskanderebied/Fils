package com.markeskanderebied.fils.domain.model

/** A file the user can share: what to call it and what is in it. */
data class CsvExport(
    val fileName: String,
    val content: String
)
