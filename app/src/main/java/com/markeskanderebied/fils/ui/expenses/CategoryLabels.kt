package com.markeskanderebied.fils.ui.expenses

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.markeskanderebied.fils.R
import com.markeskanderebied.fils.domain.model.Category

/**
 * A category's name in the phone's language. The enum itself stays free of Android
 * resources, so the domain layer keeps knowing nothing about the UI.
 */
@StringRes
fun Category.labelRes(): Int = when (this) {
    Category.FOOD -> R.string.category_food
    Category.TRANSPORT -> R.string.category_transport
    Category.BILLS -> R.string.category_bills
    Category.SHOPPING -> R.string.category_shopping
    Category.HEALTH -> R.string.category_health
    Category.OTHER -> R.string.category_other
}

@Composable
fun Category.labelText(): String = stringResource(labelRes())
