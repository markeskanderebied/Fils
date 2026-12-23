package com.markeskanderebied.fils.ui.expenses

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.markeskanderebied.fils.R
import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.Category

/**
 * Sets or removes the monthly budget of one category. Saving an empty amount removes
 * the budget, which is the only way to say "no budget" without a second button.
 */
@Composable
fun BudgetEditorDialog(
    category: Category,
    initialAmountMinor: Long?,
    onDismiss: () -> Unit,
    onSave: (Long?) -> Unit
) {
    var amount by rememberSaveable {
        mutableStateOf(initialAmountMinor?.let { MoneyFormatter.toEditableString(it) }.orEmpty())
    }
    var validation by rememberSaveable { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.budget_title, category.labelText())) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(R.string.label_budget_amount)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    text = stringResource(R.string.budget_hint),
                    style = MaterialTheme.typography.bodySmall
                )
                validation?.let { message ->
                    Text(text = stringResource(message), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val minor = MoneyFormatter.parseToMinor(amount)
                    when {
                        amount.isBlank() -> onSave(null)
                        minor == null || minor <= 0L -> validation = R.string.error_not_positive
                        else -> onSave(minor)
                    }
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
