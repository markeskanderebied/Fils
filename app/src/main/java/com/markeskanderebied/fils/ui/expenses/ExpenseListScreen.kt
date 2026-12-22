package com.markeskanderebied.fils.ui.expenses

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseListScreen(viewModel: ExpenseListViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val share by viewModel.shareEvent.collectAsStateWithLifecycle()
    val undo by viewModel.undoEvent.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showBudgetDialog by rememberSaveable { mutableStateOf(false) }
    var showRangeDialog by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editing = state.expenses.firstOrNull { it.id == editingId }
    val deleting = state.expenses.firstOrNull { it.id == deletingId }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Fils") },
                actions = {
                    TextButton(onClick = { showRangeDialog = true }) { Text("Range") }
                    TextButton(onClick = viewModel::requestCsvExport) { Text("Export") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("Add expense") },
                icon = {},
                onClick = { showAddDialog = true }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            PeriodBar(
                title = state.periodTitle,
                canGoForward = state.canGoForward,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth
            )
            val loadError = state.loadError
            if (loadError == null) {
                MonthSummaryCard(
                    label = state.summaryLabel,
                    totalFormatted = state.summaryTotalFormatted,
                    expenseCount = state.summaryExpenseCount,
                    budget = state.budget,
                    canSetBudget = state.canSetBudget,
                    onSetBudget = { showBudgetDialog = true }
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search this month") },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                CategoryFilterRow(
                    selected = state.selectedCategory,
                    onSelect = viewModel::selectCategory
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            when {
                state.isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }

                loadError != null -> LoadErrorState(
                    message = loadError,
                    onRetry = viewModel::retry
                )

                state.expenses.isEmpty() -> EmptyState(
                    periodTitle = state.periodTitle,
                    category = state.selectedCategory,
                    query = state.searchQuery,
                    isCurrentMonth = state.isCurrentMonth,
                    onClearSearch = { viewModel.updateSearchQuery("") },
                    onShowAllCategories = { viewModel.selectCategory(null) },
                    onBackToThisMonth = viewModel::useCurrentMonth
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (state.breakdown.isNotEmpty()) {
                        item { CategoryBreakdownCard(items = state.breakdown) }
                    }
                    items(items = state.expenses, key = { it.id }) { expense ->
                        ExpenseRow(
                            expense = expense,
                            onEdit = { editingId = expense.id },
                            onDelete = { deletingId = expense.id }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ExpenseEditorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { draft ->
                viewModel.add(draft)
                showAddDialog = false
            }
        )
    }

    if (editing != null) {
        ExpenseEditorDialog(
            initial = editing,
            onDismiss = { editingId = null },
            onSave = { draft ->
                viewModel.update(editing, draft)
                editingId = null
            }
        )
    }

    LaunchedEffect(share) {
        share?.let { export ->
            CsvSharing.share(context, export.fileName, export.content)
            viewModel.csvShared()
        }
    }

    LaunchedEffect(undo) {
        val deleted = undo ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "${deleted.title} deleted",
            actionLabel = "Undo",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoDelete()
        } else {
            viewModel.clearUndo()
        }
    }

    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deletingId = null },
            title = { Text("Delete this expense?") },
            text = { Text("${deleting.title} will be removed. You can undo straight after.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(deleting)
                        deletingId = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingId = null }) { Text("Keep") }
            }
        )
    }

    if (showRangeDialog) {
        DateRangeDialog(
            startMillis = state.periodStartMillis,
            endMillisExclusive = state.periodEndMillisExclusive,
            onDismiss = { showRangeDialog = false },
            onApply = { start, end ->
                viewModel.setPeriod(start, end)
                showRangeDialog = false
            },
            onUseCurrentMonth = {
                viewModel.useCurrentMonth()
                showRangeDialog = false
            }
        )
    }

    val budgetCategory = state.selectedCategory
    if (showBudgetDialog && budgetCategory != null) {
        BudgetEditorDialog(
            category = budgetCategory,
            initialAmountMinor = state.budget?.limitMinor,
            onDismiss = { showBudgetDialog = false },
            onSave = { amount ->
                viewModel.saveBudget(amount)
                showBudgetDialog = false
            }
        )
    }

    val error = state.error
    if (error != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissError,
            confirmButton = {
                TextButton(onClick = viewModel::dismissError) { Text("OK") }
            },
            text = { Text(error) }
        )
    }
}

@Composable
private fun PeriodBar(
    title: String,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onPrevious,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = "Previous month" }
        ) { Text("Prev") }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium
        )
        TextButton(
            onClick = onNext,
            enabled = canGoForward,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = "Next month" }
        ) { Text("Next") }
    }
}

@Composable
private fun MonthSummaryCard(
    label: String,
    totalFormatted: String,
    expenseCount: Int,
    budget: BudgetUiState?,
    canSetBudget: Boolean,
    onSetBudget: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = totalFormatted,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (expenseCount == 1) "1 expense" else "$expenseCount expenses",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (canSetBudget) {
                    TextButton(onClick = onSetBudget) {
                        Text(if (budget == null) "Set budget" else "Edit budget")
                    }
                }
            }
            if (budget != null) {
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { budget.spentFraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (budget.isOverBudget) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                Text(
                    text = if (budget.isOverBudget) {
                        "${budget.remainingFormatted} over the ${budget.limitFormatted} budget"
                    } else {
                        "${budget.remainingFormatted} left of ${budget.limitFormatted}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (budget.isOverBudget) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryFilterRow(selected: Category?, onSelect: (Category?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            modifier = Modifier
                .height(48.dp)
                .semantics { contentDescription = "Show all categories" },
            label = { Text("All") }
        )
        Category.entries.forEach { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(category) },
                modifier = Modifier.height(48.dp),
                label = { Text(category.label) }
            )
        }
    }
}

@Composable
private fun ExpenseRow(expense: Expense, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Edit", onClick = onEdit)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = expense.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${expense.category.label} - tap to edit",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = MoneyFormatter.format(expense.amountMinor),
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(
                onClick = onDelete,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = "Delete ${expense.title}" }
            ) { Text("Delete") }
        }
    }
}

/**
 * What the list says when there is nothing to show. It names the period on screen, so
 * an empty past month never reads like an empty current month, and it offers the way
 * out of whichever filter emptied it.
 */
@Composable
private fun EmptyState(
    periodTitle: String,
    category: Category?,
    query: String,
    isCurrentMonth: Boolean,
    onClearSearch: () -> Unit,
    onShowAllCategories: () -> Unit,
    onBackToThisMonth: () -> Unit
) {
    val title = when {
        query.isNotBlank() -> "Nothing matches \"$query\" in $periodTitle"
        category != null -> "No ${category.label} expenses in $periodTitle"
        else -> "Nothing in $periodTitle yet"
    }
    val hint = when {
        query.isNotBlank() -> "Try a different word, or clear the search."
        category != null -> "Show every category to see what is in $periodTitle."
        else -> "Tap Add expense and the total starts here."
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (query.isNotBlank()) {
                    TextButton(onClick = onClearSearch) { Text("Clear search") }
                }
                if (category != null) {
                    TextButton(onClick = onShowAllCategories) { Text("Show all categories") }
                }
                if (!isCurrentMonth) {
                    TextButton(onClick = onBackToThisMonth) { Text("Back to this month") }
                }
            }
        }
    }
}

/**
 * Shown instead of the list when the window could not be read at all. It keeps the
 * message the database gave and a way back in, rather than a list that looks empty.
 */
@Composable
private fun LoadErrorState(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Could not read this period",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
            Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) {
                Text("Try again")
            }
        }
    }
}
