package com.markeskanderebied.fils.core

/**
 * The search box's text as a SQL `LIKE` pattern meaning "contains this".
 *
 * SQLite treats `%` and `_` in a pattern as wildcards, so a user who types either of
 * them means the character, not a match-anything: both are escaped here, along with
 * the escape character itself. The queries that use this pattern say `ESCAPE '\'`.
 */
object SearchPattern {

    /** A blank query becomes a pattern that matches every row. */
    fun contains(query: String): String {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return "%"
        val escaped = trimmed
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        return "%$escaped%"
    }
}
