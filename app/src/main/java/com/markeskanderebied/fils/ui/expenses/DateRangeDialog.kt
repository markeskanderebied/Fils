package com.markeskanderebied.fils.ui.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.markeskanderebied.fils.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

private enum class Bound { START, END }

/**
 * Picks the window the list shows. Both bounds are whole days, and the end is stored
 * exclusive, so the last day the user picked is included.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeDialog(
    startMillis: Long,
    endMillisExclusive: Long,
    onDismiss: () -> Unit,
    onApply: (startMillis: Long, endMillisExclusive: Long) -> Unit,
    onUseCurrentMonth: () -> Unit
) {
    var start by rememberSaveable { mutableStateOf(startOfDay(startMillis)) }
    var endExclusive by rememberSaveable { mutableStateOf(startOfDay(endMillisExclusive)) }
    var picking by rememberSaveable { mutableStateOf<Bound?>(null) }
    val isValid = endExclusive > start

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.title_date_range)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BoundRow(
                    label = stringResource(R.string.label_from),
                    value = formatDay(start),
                    onClick = { picking = Bound.START }
                )
                BoundRow(
                    label = stringResource(R.string.label_to),
                    value = formatDay(endExclusive - 1L),
                    onClick = { picking = Bound.END }
                )
                if (!isValid) {
                    Text(
                        text = stringResource(R.string.range_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                TextButton(onClick = onUseCurrentMonth) {
                    Text(stringResource(R.string.action_back_to_this_month))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = isValid, onClick = { onApply(start, endExclusive) }) {
                Text(stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )

    val pickingBound = picking
    if (pickingBound != null) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (pickingBound == Bound.START) start else endExclusive - 1L
        )
        DatePickerDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = pickerState.selectedDateMillis
                        if (picked != null) {
                            if (pickingBound == Bound.START) {
                                start = startOfDay(picked)
                            } else {
                                endExclusive = startOfDay(picked) + DAY_MILLIS
                            }
                        }
                        picking = null
                    }
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { picking = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun BoundRow(label: String, value: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, modifier = Modifier.weight(1f))
        Text(text = value)
        TextButton(onClick = onClick) { Text(stringResource(R.string.action_change)) }
    }
}

private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun formatDay(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))
