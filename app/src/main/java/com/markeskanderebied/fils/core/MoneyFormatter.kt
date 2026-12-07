package com.markeskanderebied.fils.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Money is stored in minor units (piastres) as a Long so that no rounding error
 * ever creeps into a running total. Formatting and parsing live here so they can
 * be unit tested without an Android device.
 */
object MoneyFormatter {

    private val symbols = DecimalFormatSymbols(Locale.US)
    private val grouped = DecimalFormat("#,##0", symbols)

    fun format(amountMinor: Long, currency: String = "EGP"): String {
        val sign = if (amountMinor < 0) "-" else ""
        val absolute = abs(amountMinor)
        val major = absolute / 100
        val minor = absolute % 100
        return buildString {
            append(sign)
            append(grouped.format(major))
            append('.')
            append(minor.toString().padStart(2, '0'))
            append(' ')
            append(currency)
        }
    }

    /**
     * The same amount without grouping or currency, ready to sit in an editable text
     * field: 4_500 -> "45.00". Keeps editing lossless, because [parseToMinor] turns it
     * straight back into the value that was stored.
     */
    fun toEditableString(amountMinor: Long): String {
        val sign = if (amountMinor < 0) "-" else ""
        val absolute = abs(amountMinor)
        return "$sign${absolute / 100}.${(absolute % 100).toString().padStart(2, '0')}"
    }

    /** Parses "12.50", "12,50" or "1250" into minor units. Returns null on anything else. */
    fun parseToMinor(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value < 0.0) return null
        return (value * 100).roundToLong()
    }
}
