package com.markeskanderebied.fils.core

import org.junit.Assert.assertEquals
import org.junit.Test

/** The search text as a LIKE pattern, with the user's own wildcards kept literal. */
class SearchPatternTest {

    @Test
    fun `a word becomes a contains pattern`() {
        assertEquals("%coffee%", SearchPattern.contains("coffee"))
    }

    @Test
    fun `spaces around the query are dropped`() {
        assertEquals("%coffee%", SearchPattern.contains("  coffee  "))
    }

    @Test
    fun `a blank query matches every row`() {
        assertEquals("%", SearchPattern.contains(""))
        assertEquals("%", SearchPattern.contains("   "))
    }

    @Test
    fun `a percent sign is a character, not a wildcard`() {
        assertEquals("%50\\% off%", SearchPattern.contains("50% off"))
    }

    @Test
    fun `an underscore is a character too`() {
        assertEquals("%a\\_b%", SearchPattern.contains("a_b"))
    }

    @Test
    fun `a backslash is escaped before anything else`() {
        assertEquals("%a\\\\b%", SearchPattern.contains("a\\b"))
        assertEquals("%\\\\\\%%", SearchPattern.contains("\\%"))
    }
}
