package com.markeskanderebied.fils.ui.expenses

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.markeskanderebied.fils.R
import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ExpenseDraft

/**
 * One dialog for both paths. Pass [initial] to edit a saved expense; leave it null to
 * add a new one. An edit starts from the stored values and keeps the original date,
 * while a new expense is stamped with the current time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEditorDialog(
    initial: Expense? = null,
    onDismiss: () -> Unit,
    onSave: (ExpenseDraft) -> Unit
) {
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var amount by rememberSaveable {
        mutableStateOf(initial?.let { MoneyFormatter.toEditableString(it.amountMinor) }.orEmpty())
    }
    var category by rememberSaveable { mutableStateOf(initial?.category ?: Category.FOOD) }
    // A name only counts as missing once Save has been pressed; the amount speaks up
    // as soon as it cannot be read.
    var repeatMonthly by rememberSaveable { mutableStateOf(initial?.repeatMonthly ?: false) }
    var attemptedSave by rememberSaveable { mutableStateOf(false) }
    val titleError = if (attemptedSave) ExpenseFormValidation.titleError(title) else null
    val amountError = if (attemptedSave) {
        ExpenseFormValidation.missingAmountError(amount)
    } else {
        ExpenseFormValidation.amountError(amount)
    }
    val titleErrorMessage = titleError?.let { stringResource(it) }
    val amountErrorMessage = amountError?.let { stringResource(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.title_new_expense else R.string.title_edit_expense
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.label_expense_title)) },
                    singleLine = true,
                    isError = titleErrorMessage != null,
                    supportingText = titleErrorMessage?.let { message -> { Text(message) } }
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(R.string.label_amount)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = amountErrorMessage != null,
                    supportingText = amountErrorMessage?.let { message -> { Text(message) } }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.repeat_monthly),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = repeatMonthly, onCheckedChange = { repeatMonthly = it })
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Category.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            modifier = Modifier.height(48.dp),
                            label = { Text(option.labelText()) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    attemptedSave = true
                    val minor = MoneyFormatter.parseToMinor(amount)
                    val usable = ExpenseFormValidation.titleError(title) == null &&
                        ExpenseFormValidation.missingAmountError(amount) == null
                    if (usable && minor != null) {
                        onSave(
                            ExpenseDraft(
                                title = title,
                                amountMinor = minor,
                                category = category,
                                dateMillis = initial?.dateMillis ?: System.currentTimeMillis(),
                                repeatMonthly = repeatMonthly
                            )
                        )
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
