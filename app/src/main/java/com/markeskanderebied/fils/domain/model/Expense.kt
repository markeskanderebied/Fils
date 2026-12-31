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
    val note: String = "",
    /** True when this is the newest occurrence of a monthly repeat. */
    val repeatMonthly: Boolean = false
)

data class ExpenseDraft(
    val title: String,
    val amountMinor: Long,
    val category: Category,
    val dateMillis: Long,
    val note: String = "",
    val repeatMonthly: Boolean = false
)

fun ExpenseDraft.toExpense(): Expense = Expense(
    title = title.trim(),
    amountMinor = amountMinor,
    category = category,
    dateMillis = dateMillis,
    note = note.trim(),
    repeatMonthly = repeatMonthly
)
