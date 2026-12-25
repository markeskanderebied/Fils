package com.markeskanderebied.fils.domain.model

/** The currencies the app can show amounts in. The code is what people read. */
enum class Currency(val code: String) {
    EGP("EGP"),
    USD("USD"),
    EUR("EUR"),
    GBP("GBP"),
    SAR("SAR"),
    AED("AED")
}

/** How the app picks its colours: the phone's setting, or one the user chose. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** What the user has chosen about the way the app looks. */
data class Settings(
    val currency: Currency = Currency.EGP,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)
