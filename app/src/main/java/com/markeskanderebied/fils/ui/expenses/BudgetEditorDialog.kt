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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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
    var validation by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${category.label} budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Budget for the month (EGP)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    text = "Leave it empty to remove the budget.",
                    style = MaterialTheme.typography.bodySmall
                )
                validation?.let { message ->
                    Text(text = message, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val minor = MoneyFormatter.parseToMinor(amount)
                    when {
                        amount.isBlank() -> onSave(null)
                        minor == null || minor <= 0L -> validation = "Enter an amount greater than zero"
                        else -> onSave(minor)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
