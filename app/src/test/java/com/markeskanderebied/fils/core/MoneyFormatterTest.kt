package com.markeskanderebied.fils.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun `formats a whole amount with thousands separator`() {
        assertEquals("1,250.00 EGP", MoneyFormatter.format(125_000L))
    }

    @Test
    fun `formats an amount under one pound`() {
        assertEquals("0.05 EGP", MoneyFormatter.format(5L))
    }

    @Test
    fun `formats a negative amount`() {
        assertEquals("-12.30 EGP", MoneyFormatter.format(-1_230L))
    }

    @Test
    fun `parses a decimal amount into minor units`() {
        assertEquals(1_250L, MoneyFormatter.parseToMinor("12.50"))
    }

    @Test
    fun `parses an amount with a thousands separator`() {
        assertEquals(250_000L, MoneyFormatter.parseToMinor("2,500"))
    }

    @Test
    fun `returns null for text that is not a number`() {
        assertNull(MoneyFormatter.parseToMinor("coffee"))
    }

    @Test
    fun `returns null for an empty string`() {
        assertNull(MoneyFormatter.parseToMinor("   "))
    }

    @Test
    fun `renders minor units as a plain editable amount`() {
        assertEquals("45.00", MoneyFormatter.toEditableString(4_500L))
    }

    @Test
    fun `pads a single piastre when rendering for editing`() {
        assertEquals("0.05", MoneyFormatter.toEditableString(5L))
    }

    @Test
    fun `an editable amount parses back to the same minor units`() {
        val amount = 12_345L
        assertEquals(amount, MoneyFormatter.parseToMinor(MoneyFormatter.toEditableString(amount)))
    }
}
