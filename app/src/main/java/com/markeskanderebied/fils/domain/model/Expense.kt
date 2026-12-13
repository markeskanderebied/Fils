package com.markeskanderebied.fils.domain.model

enum class Category(val label: String) {
    FOOD("Food"),
    TRANSPORT("Transport"),
    BILLS("Bills"),
    SHOPPING("Shopping"),
    HEALTH("Health"),
    OTHER("Other");

    companion object {
        fun fromStorage(value: String): Category = entries.firstOrNull { it.name == value } ?: OTHER
    }
}

data class Expense(
    val id: Long = 0L,
    val title: String,
    val amountMinor: Long,
    val category: Category,
    val dateMillis: Long,
    val note: String = ""
)

data class ExpenseDraft(
    val title: String,
    val amountMinor: Long,
    val category: Category,
    val dateMillis: Long,
    val note: String = ""
)

fun ExpenseDraft.toExpense(): Expense = Expense(
    title = title.trim(),
    amountMinor = amountMinor,
    category = category,
    dateMillis = dateMillis,
    note = note.trim()
)

/**
 * True when [query] appears in the title or the note, ignoring case. A blank query
 * matches everything, so an empty search box never hides rows.
 */
fun Expense.matchesSearch(query: String): Boolean {
    val needle = query.trim()
    if (needle.isEmpty()) return true
    return title.contains(needle, ignoreCase = true) || note.contains(needle, ignoreCase = true)
}
