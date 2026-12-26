package com.markeskanderebied.fils.domain.model

/** What an import did, so the screen can say it in one line. */
data class ImportSummary(
    val added: Int = 0,
    val duplicates: Int = 0,
    val unreadable: Int = 0
)
