package com.markeskanderebied.fils.ui.expenses

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.markeskanderebied.fils.R
import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseListScreen(
    onOpenSettings: () -> Unit = {},
    viewModel: ExpenseListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val share by viewModel.shareEvent.collectAsStateWithLifecycle()
    val allCsv by viewModel.allCsvEvent.collectAsStateWithLifecycle()
    val importSummary by viewModel.importEvent.collectAsStateWithLifecycle()
    val needsNotificationPermission by viewModel.notificationPermissionEvent.collectAsStateWithLifecycle()
    val undo by viewModel.undoEvent.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showBudgetDialog by rememberSaveable { mutableStateOf(false) }
    var showRangeDialog by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var exportTarget by remember { mutableStateOf<Uri?>(null) }
    val scope = rememberCoroutineScope()
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editing = state.expenses.firstOrNull { it.id == editingId }
    val deleting = state.expenses.firstOrNull { it.id == deletingId }

    val askForNotifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.notificationPermissionAnswered() }

    LaunchedEffect(needsNotificationPermission) {
        if (!needsNotificationPermission) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.notificationPermissionAnswered()
        }
    }

    val createCsvFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            exportTarget = uri
            viewModel.requestAllCsvExport()
        }
    }

    val openCsvFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader().readText()
                        }
                    }.getOrNull()
                }
                if (text == null) {
                    snackbarHostState.showSnackbar(context.getString(R.string.error_import))
                } else {
                    viewModel.importCsv(text)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    TextButton(onClick = { showRangeDialog = true }) {
                        Text(stringResource(R.string.action_range))
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.action_more)
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_export_month)) },
                                onClick = {
                                    showMenu = false
                                    viewModel.requestCsvExport()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_export_all)) },
                                onClick = {
                                    showMenu = false
                                    createCsvFile.launch(EXPORT_FILE_NAME)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_import)) },
                                onClick = {
                                    showMenu = false
                                    openCsvFile.launch(arrayOf("text/*", "text/csv", "text/comma-separated-values"))
                                }
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.action_settings)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.action_add_expense)) },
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
            if (!state.loadFailed) {
                MonthSummaryCard(
                    label = summaryLabel(state),
                    totalFormatted = state.summaryTotalFormatted,
                    expenseCount = state.summaryExpenseCount,
                    budget = state.budget,
                    canSetBudget = state.canSetBudget,
                    onSetBudget = { showBudgetDialog = true },
                    rate = state.rate
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search_this_month)) },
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

                state.loadFailed -> LoadErrorState(onRetry = viewModel::retry)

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
                            currencyCode = state.currencyCode,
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

    LaunchedEffect(allCsv, exportTarget) {
        val export = allCsv ?: return@LaunchedEffect
        val target = exportTarget ?: return@LaunchedEffect
        val written = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(target)?.use { stream ->
                    stream.write(export.content.toByteArray())
                    true
                } ?: false
            }.getOrDefault(false)
        }
        if (!written) {
            snackbarHostState.showSnackbar(context.getString(R.string.error_csv))
        }
        viewModel.allCsvWritten()
        exportTarget = null
    }

    LaunchedEffect(importSummary) {
        val summary = importSummary ?: return@LaunchedEffect
        val message = if (summary.added == 0 && summary.duplicates == 0) {
            context.getString(R.string.import_nothing)
        } else {
            context.getString(R.string.import_done, summary.added, summary.duplicates)
        }
        snackbarHostState.showSnackbar(message)
        viewModel.importShown()
    }

    LaunchedEffect(undo) {
        val deleted = undo ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = context.getString(R.string.deleted_message, deleted.title),
            actionLabel = context.getString(R.string.action_undo),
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
            title = { Text(stringResource(R.string.delete_title)) },
            text = {
                Text(stringResource(R.string.delete_body, deleting.title))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(deleting)
                        deletingId = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingId = null }) {
                    Text(stringResource(R.string.action_keep))
                }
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
        val message = stringResource(
            when (error) {
                UiError.LOAD -> R.string.error_load
                UiError.SAVE_EXPENSE -> R.string.error_save_expense
                UiError.UPDATE_EXPENSE -> R.string.error_update_expense
                UiError.RESTORE_EXPENSE -> R.string.error_restore_expense
                UiError.SAVE_BUDGET -> R.string.error_save_budget
                UiError.CSV -> R.string.error_csv
                UiError.IMPORT -> R.string.error_import
            }
        )
        AlertDialog(
            onDismissRequest = viewModel::dismissError,
            confirmButton = {
                TextButton(onClick = viewModel::dismissError) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            text = { Text(message) }
        )
    }
}

/** The card's wording, in the phone's language, from what the state is counting. */
@Composable
private fun summaryLabel(state: ExpenseListUiState): String = when (state.summaryKind) {
    SummaryKind.SPENT -> if (state.isCurrentMonth) {
        stringResource(R.string.summary_spent_this_month)
    } else {
        stringResource(R.string.summary_spent_in, state.periodTitle)
    }

    SummaryKind.CATEGORY -> {
        val name = state.selectedCategory?.labelText().orEmpty()
        if (state.isCurrentMonth) {
            stringResource(R.string.summary_category_this_month, name)
        } else {
            stringResource(R.string.summary_category_in, name, state.periodTitle)
        }
    }

    SummaryKind.MATCHING -> if (state.isCurrentMonth) {
        stringResource(R.string.summary_matching_this_month)
    } else {
        stringResource(R.string.summary_matching_in, state.periodTitle)
    }
}

@Composable
private fun PeriodBar(
    title: String,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val previousDescription = stringResource(R.string.action_previous_month)
    val nextDescription = stringResource(R.string.action_next_month)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onPrevious,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = previousDescription }
        ) { Text(stringResource(R.string.label_previous)) }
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
                .semantics { contentDescription = nextDescription }
        ) { Text(stringResource(R.string.label_next)) }
    }
}

@Composable
private fun MonthSummaryCard(
    label: String,
    totalFormatted: String,
    expenseCount: Int,
    budget: BudgetUiState?,
    canSetBudget: Boolean,
    onSetBudget: () -> Unit,
    rate: RateUiState? = null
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
                        text = pluralStringResource(
                            R.plurals.expense_count,
                            expenseCount,
                            expenseCount
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (rate != null) {
                        Text(
                            text = if (rate.hasRate) {
                                stringResource(R.string.rate_line, rate.perEgp, rate.code, rate.date)
                            } else {
                                stringResource(R.string.rate_missing)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (canSetBudget) {
                    TextButton(onClick = onSetBudget) {
                        Text(
                            stringResource(
                                if (budget == null) R.string.action_set_budget
                                else R.string.action_edit_budget
                            )
                        )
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
                        stringResource(
                            R.string.budget_over,
                            budget.remainingFormatted,
                            budget.limitFormatted
                        )
                    } else {
                        stringResource(
                            R.string.budget_left,
                            budget.remainingFormatted,
                            budget.limitFormatted
                        )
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
    val allCategories = stringResource(R.string.action_show_all_categories)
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
                .semantics { contentDescription = allCategories },
            label = { Text(stringResource(R.string.chip_all)) }
        )
        Category.entries.forEach { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(category) },
                modifier = Modifier.height(48.dp),
                label = { Text(category.labelText()) }
            )
        }
    }
}

@Composable
private fun ExpenseRow(
    expense: Expense,
    currencyCode: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val deleteDescription = stringResource(R.string.action_delete_named, expense.title)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = stringResource(R.string.action_edit),
                onClick = onEdit
            )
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
                    text = stringResource(
                        if (expense.repeatMonthly) R.string.row_hint_monthly else R.string.row_hint,
                        expense.category.labelText()
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = MoneyFormatter.format(expense.amountMinor, currencyCode),
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(
                onClick = onDelete,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = deleteDescription }
            ) { Text(stringResource(R.string.action_delete)) }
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
        query.isNotBlank() -> stringResource(R.string.empty_matches, query, periodTitle)
        category != null -> stringResource(
            R.string.empty_category,
            category.labelText(),
            periodTitle
        )
        else -> stringResource(R.string.empty_window, periodTitle)
    }
    val hint = when {
        query.isNotBlank() -> stringResource(R.string.empty_matches_hint)
        category != null -> stringResource(R.string.empty_category_hint, periodTitle)
        else -> stringResource(R.string.empty_window_hint)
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
                    TextButton(onClick = onClearSearch) {
                        Text(stringResource(R.string.action_clear_search))
                    }
                }
                if (category != null) {
                    TextButton(onClick = onShowAllCategories) {
                        Text(stringResource(R.string.action_show_all_categories))
                    }
                }
                if (!isCurrentMonth) {
                    TextButton(onClick = onBackToThisMonth) {
                        Text(stringResource(R.string.action_back_to_this_month))
                    }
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
private fun LoadErrorState(onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.load_error_title),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.load_error_hint),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
            Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) {
                Text(stringResource(R.string.action_try_again))
            }
        }
    }
}

private const val EXPORT_FILE_NAME = "fils-expenses.csv"
