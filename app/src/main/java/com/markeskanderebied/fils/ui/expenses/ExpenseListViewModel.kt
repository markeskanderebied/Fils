package com.markeskanderebied.fils.ui.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.core.PeriodLabels
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.CategoryTotal
import com.markeskanderebied.fils.domain.model.CsvExport
import com.markeskanderebied.fils.domain.model.Currency
import com.markeskanderebied.fils.domain.model.ExchangeRate
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ExpenseDraft
import com.markeskanderebied.fils.domain.model.ImportSummary
import com.markeskanderebied.fils.domain.model.MonthBounds
import com.markeskanderebied.fils.domain.model.MonthRange
import com.markeskanderebied.fils.domain.model.MonthlyBudget
import com.markeskanderebied.fils.domain.model.Settings
import com.markeskanderebied.fils.domain.usecase.AddExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.BudgetAlertOutcome
import com.markeskanderebied.fils.domain.usecase.BuildMonthCsvUseCase
import com.markeskanderebied.fils.domain.usecase.CheckBudgetAlertsUseCase
import com.markeskanderebied.fils.domain.usecase.ClearBudgetUseCase
import com.markeskanderebied.fils.domain.usecase.DeleteExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.ExportAllExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.ImportExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveBudgetsUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveCategoryTotalsUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveExchangeRateUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.RefreshExchangeRatesUseCase
import com.markeskanderebied.fils.domain.widgets.HomeWidgetRefresher
import com.markeskanderebied.fils.domain.usecase.ObserveSettingsUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveMonthlyTotalUseCase
import com.markeskanderebied.fils.domain.usecase.RestoreExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.SetBudgetUseCase
import com.markeskanderebied.fils.domain.usecase.UpdateExpenseUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the card needs to show a budget next to the total, already formatted. */
data class BudgetUiState(
    val limitMinor: Long,
    val limitFormatted: String,
    val remainingFormatted: String,
    val spentFraction: Float,
    val isOverBudget: Boolean
)

/** What the summary card is counting: the window, one category in it, or a search. */
enum class SummaryKind { SPENT, CATEGORY, MATCHING }

/** Something the screen has to tell the user about, in the phone's language. */
enum class UiError { LOAD, SAVE_EXPENSE, UPDATE_EXPENSE, RESTORE_EXPENSE, SAVE_BUDGET, CSV, IMPORT }

/** One bar of the period breakdown. */
data class CategoryBreakdownItem(
    val category: Category,
    val totalFormatted: String,
    val shareFraction: Float,
    val shareLabel: String
)

/** The rate line under the total: what one pound buys, and the day the provider says. */
data class RateUiState(
    val perEgp: String,
    val code: String,
    val date: String,
    /** False when no rate has ever been fetched, so the amounts are still in pounds. */
    val hasRate: Boolean
)

data class ExpenseListUiState(
    /** The period's expenses, after the category filter and the search. */
    val expenses: List<Expense> = emptyList(),
    val selectedCategory: Category? = null,
    val searchQuery: String = "",
    /** The window the list is showing. Defaults to the current month. */
    val periodStartMillis: Long = MonthBounds.current().startMillis,
    val periodEndMillisExclusive: Long = MonthBounds.current().endMillisExclusive,
    /** Title for the period bar: a month name, or both dates for a custom window. */
    val periodTitle: String = "This month",
    /** False once the window has reached the current month, so the app never shows the future. */
    val canGoForward: Boolean = false,
    /** True while the window on screen is the current month. */
    val isCurrentMonth: Boolean = true,
    /** Which wording the card needs; the screen turns it into the phone's language. */
    val summaryKind: SummaryKind = SummaryKind.SPENT,
    /** The code amounts are shown in, from the settings screen. */
    val currencyCode: String = "EGP",
    val summaryTotalFormatted: String = MoneyFormatter.format(0L),
    val summaryExpenseCount: Int = 0,
    /** The rate the amounts were converted with, when the currency is not the one stored. */
    val rate: RateUiState? = null,
    val budget: BudgetUiState? = null,
    /** Budgets are monthly, so they only apply while the current month is on screen. */
    val canSetBudget: Boolean = false,
    /** How the period splits across categories, biggest first. Empty while filtering. */
    val breakdown: List<CategoryBreakdownItem> = emptyList(),
    val isLoading: Boolean = true,
    /** Set when the window could not be read; the list steps aside for a retry. */
    val loadFailed: Boolean = false,
    /** Set when a write was rejected; the screen shows it in a dialog. */
    val error: UiError? = null
)

/** The rows of one window and its totals, or the reason they could not be read. */
private sealed interface PeriodData

private data class PeriodSnapshot(
    val range: MonthRange,
    val expenses: List<Expense>,
    val totals: List<CategoryTotal>,
    val totalMinor: Long,
    val budgets: List<MonthlyBudget>
) : PeriodData

private data object PeriodFailure : PeriodData

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExpenseListViewModel @Inject constructor(
    observeExpenses: ObserveExpensesUseCase,
    observeMonthlyTotal: ObserveMonthlyTotalUseCase,
    observeCategoryTotals: ObserveCategoryTotalsUseCase,
    observeBudgets: ObserveBudgetsUseCase,
    observeSettings: ObserveSettingsUseCase,
    observeRate: ObserveExchangeRateUseCase,
    private val refreshRates: RefreshExchangeRatesUseCase,
    private val homeWidget: HomeWidgetRefresher,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val updateExpenseUseCase: UpdateExpenseUseCase,
    private val deleteExpenseUseCase: DeleteExpenseUseCase,
    private val setBudgetUseCase: SetBudgetUseCase,
    private val clearBudgetUseCase: ClearBudgetUseCase,
    private val buildMonthCsvUseCase: BuildMonthCsvUseCase,
    private val exportAllExpenses: ExportAllExpensesUseCase,
    private val importExpenses: ImportExpensesUseCase,
    private val checkBudgetAlerts: CheckBudgetAlertsUseCase,
    private val restoreExpenseUseCase: RestoreExpenseUseCase
) : ViewModel() {

    private val errorFlow = MutableStateFlow<UiError?>(null)
    private val categoryFilter = MutableStateFlow<Category?>(null)
    private val searchQuery = MutableStateFlow("")

    /** The window on screen: the current month until the user picks another one. */
    private val period = MutableStateFlow(MonthBounds.current())

    private val shareEventFlow = MutableStateFlow<CsvExport?>(null)
    private val undoFlow = MutableStateFlow<Expense?>(null)

    /** A CSV waiting to be handed to the share sheet. The screen clears it when done. */
    val shareEvent: StateFlow<CsvExport?> = shareEventFlow.asStateFlow()

    private val allCsvFlow = MutableStateFlow<CsvExport?>(null)

    /** The whole history as CSV, waiting for the screen to write it where the user chose. */
    val allCsvEvent: StateFlow<CsvExport?> = allCsvFlow.asStateFlow()

    private val importFlow = MutableStateFlow<ImportSummary?>(null)

    /** What the last import did, until the screen has said it. */
    val importEvent: StateFlow<ImportSummary?> = importFlow.asStateFlow()

    private val permissionFlow = MutableStateFlow(false)

    /** True when a budget alert is waiting for the notification permission. */
    val notificationPermissionEvent: StateFlow<Boolean> = permissionFlow.asStateFlow()

    /** The app asks for notifications once; a no is an answer, not a question again. */
    private var askedForNotifications = false

    /** The expense just deleted, while the screen still offers to bring it back. */
    val undoEvent: StateFlow<Expense?> = undoFlow.asStateFlow()

    /** Bumped by [retry], which starts the reads again after a failure. */
    private val retryTicks = MutableStateFlow(0)

    init {
        // A rate is fetched once a day, off the main thread and never on the way to the
        // screen: a failure leaves the cached rate in place.
        viewModelScope.launch {
            observeSettings().map { it.currency }.distinctUntilChanged().collect {
                runCatching { refreshRates() }
            }
        }
    }

    /**
     * The rows of the chosen window and its totals travel together, so the list and the
     * breakdown always describe the same period. A read that throws becomes a
     * [PeriodFailure] instead of killing the screen.
     */
    /**
     * The settings and the rate for the currency they name. A currency with no rate yet
     * still produces a pair, with a null rate, so the screen can say so instead of
     * showing pounds under a dollar sign.
     */
    private val settingsWithRate: Flow<Pair<Settings, ExchangeRate?>> = observeSettings()
        .map { it.currency }
        .distinctUntilChanged()
        .flatMapLatest { currency ->
            if (currency == Currency.EGP) flowOf(null) else observeRate(currency.code)
        }
        .combine(observeSettings()) { rate, settings -> settings to rate }

    /** The two things the user can narrow the period with, kept together for combine. */
    private val filters = combine(categoryFilter, searchQuery) { category, query ->
        category to query
    }

    /**
     * The rows, their total and the breakdown, all for the window and the filters on
     * screen. The category and the search text go into the query itself, so what the
     * list holds is already what the user asked for.
     */
    private val periodData: Flow<PeriodData> = combine(period, filters, retryTicks) { range, activeFilters, _ ->
        range to activeFilters
    }
        .flatMapLatest { (range, activeFilters) ->
            val (category, query) = activeFilters
            combine(
                observeExpenses(range, category, query),
                observeCategoryTotals(range),
                observeMonthlyTotal(range, category, query),
                observeBudgets()
            ) { rows, totals, total, budgets ->
                PeriodSnapshot(range, rows, totals, total, budgets)
            }
                .map<PeriodSnapshot, PeriodData> { it }
                // A read that throws ends this flow, so the screen keeps the message and
                // retry() starts a fresh one instead of leaving a spinner forever.
                .catch { emit(PeriodFailure) }
        }

    val uiState: StateFlow<ExpenseListUiState> = combine(
        period,
        periodData,
        filters,
        errorFlow,
        settingsWithRate
    ) { range, data, activeFilters, error, settingsAndRate: Pair<Settings, ExchangeRate?> ->
        val (category, query) = activeFilters
        val settings = settingsAndRate.first
        val rate = settingsAndRate.second
        val money: (Long) -> String = { minor -> formatIn(settings.currency, rate, minor) }
        val currentMonth = MonthBounds.current()
        val isCurrentMonth = range == currentMonth
        val periodLabel = if (isCurrentMonth) {
            "this month"
        } else {
            PeriodLabels.format(range.startMillis, range.endMillisExclusive)
        }
        val windowMonthStart = MonthBounds.of(range.startMillis)
        val periodTitle = if (windowMonthStart == range) {
            PeriodLabels.month(range.startMillis)
        } else {
            periodLabel
        }
        val canGoForward = windowMonthStart.startMillis < currentMonth.startMillis

        when (val current = data) {
            is PeriodFailure -> ExpenseListUiState(
                selectedCategory = category,
                searchQuery = query,
                periodStartMillis = range.startMillis,
                periodEndMillisExclusive = range.endMillisExclusive,
                periodTitle = periodTitle,
                canGoForward = canGoForward,
                isCurrentMonth = isCurrentMonth,
                summaryKind = SummaryKind.SPENT,
                isLoading = false,
                loadFailed = true,
                error = error
            )

            is PeriodSnapshot -> {
                val visible = current.expenses
                // The budget watches the whole category in the current month, so
                // searching inside it never makes a budget look healthier than it is.
                // The per-category totals are not narrowed by the search.
                val categorySpentMinor = category
                    ?.let { selected -> current.totals.firstOrNull { it.category == selected }?.totalMinor }
                    ?: 0L
                ExpenseListUiState(
                    expenses = visible,
                    selectedCategory = category,
                    searchQuery = query,
                    periodStartMillis = range.startMillis,
                    periodEndMillisExclusive = range.endMillisExclusive,
                    periodTitle = periodTitle,
                    canGoForward = canGoForward,
                    isCurrentMonth = isCurrentMonth,
                    summaryKind = when {
                        category != null -> SummaryKind.CATEGORY
                        query.isNotBlank() -> SummaryKind.MATCHING
                        else -> SummaryKind.SPENT
                    },
                    // The total comes from the same WHERE clause as the rows, so the
                    // card and the list can never disagree about what is on screen.
                    summaryTotalFormatted = money(current.totalMinor),
                    rate = rateState(settings.currency, rate),
                    summaryExpenseCount = visible.size,
                    budget = if (isCurrentMonth && category != null) {
                        budgetState(current.budgets, category, categorySpentMinor, money)
                    } else {
                        null
                    },
                    canSetBudget = isCurrentMonth && category != null,
            currencyCode = settings.currency.code,
                    // The breakdown describes the whole period, so it steps aside while
                    // one category is selected and the card already answers the question.
                    breakdown = if (category == null) {
                        breakdownOf(current.totals, money)
                    } else {
                        emptyList()
                    },
                    isLoading = false,
                    error = error
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseListUiState()
    )

    fun selectCategory(category: Category?) {
        categoryFilter.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    /** Shows another window. The end is exclusive, so it is the day after the last day. */
    fun setPeriod(startMillis: Long, endMillisExclusive: Long) {
        if (endMillisExclusive <= startMillis) return
        period.value = MonthRange(startMillis, endMillisExclusive)
    }

    fun useCurrentMonth() {
        period.value = MonthBounds.current()
    }

    /** Starts the reads again after a failed load, for the Try again button. */
    fun retry() {
        retryTicks.value = retryTicks.value + 1
    }

    /** Steps back one calendar month, which also leaves a custom window behind. */
    fun previousMonth() {
        val windowMonthStart = MonthBounds.of(period.value.startMillis)
        period.value = MonthBounds.of(windowMonthStart.startMillis - 1L)
    }

    /** Steps forward one calendar month, never past the current one. */
    fun nextMonth() {
        val windowMonthStart = MonthBounds.of(period.value.startMillis)
        val next = MonthBounds.of(windowMonthStart.endMillisExclusive)
        if (next.startMillis > MonthBounds.current().startMillis) return
        period.value = next
    }

    /** Pass null to remove the budget of the category the list is filtered to. */
    fun saveBudget(amountMinor: Long?) {
        val category = categoryFilter.value ?: return
        submit(
            failure = UiError.SAVE_BUDGET,
            write = {
                if (amountMinor == null) {
                    clearBudgetUseCase(category)
                } else {
                    setBudgetUseCase(MonthlyBudget(category = category, amountMinor = amountMinor))
                }
            },
            onSuccess = ::checkAlerts
        )
    }

    fun add(draft: ExpenseDraft) = submit(
        failure = UiError.SAVE_EXPENSE,
        write = { addExpenseUseCase(draft) },
        onSuccess = ::checkAlerts
    )

    fun update(expense: Expense, draft: ExpenseDraft) = submit(
        failure = UiError.UPDATE_EXPENSE,
        write = { updateExpenseUseCase(expense.id, draft) },
        onSuccess = ::checkAlerts
    )

    fun delete(expense: Expense) {
        viewModelScope.launch {
            deleteExpenseUseCase(expense.id)
            undoFlow.value = expense
        }
    }

    /** Puts the expense that was just deleted back, exactly as it was. */
    fun undoDelete() {
        val expense = undoFlow.value ?: return
        undoFlow.value = null
        submit(
            failure = UiError.RESTORE_EXPENSE,
            write = { restoreExpenseUseCase(expense) },
            onSuccess = ::checkAlerts
        )
    }

    /** The screen calls this when the offer to undo has gone away. */
    fun clearUndo() {
        undoFlow.value = null
    }

    fun requestCsvExport() {
        viewModelScope.launch {
            runCatching { buildMonthCsvUseCase(period.value) }
                .onSuccess { export -> shareEventFlow.value = export }
                .onFailure { errorFlow.value = UiError.CSV }
        }
    }

    fun csvShared() {
        shareEventFlow.value = null
    }

    /** Builds the whole history as one CSV file for the picker the screen opens. */
    fun requestAllCsvExport() {
        viewModelScope.launch {
            runCatching { exportAllExpenses() }
                .onSuccess { export -> allCsvFlow.value = export }
                .onFailure { errorFlow.value = UiError.CSV }
        }
    }

    fun allCsvWritten() {
        allCsvFlow.value = null
    }

    /** Reads a CSV file the user picked and adds whatever is not already stored. */
    fun importCsv(text: String) {
        viewModelScope.launch {
            runCatching { importExpenses(text) }
                .onSuccess { summary ->
                    importFlow.value = summary
                    checkAlerts()
                }
                .onFailure { errorFlow.value = UiError.IMPORT }
        }
    }

    fun importShown() {
        importFlow.value = null
    }

    fun notificationPermissionAnswered() {
        permissionFlow.value = false
    }

    /**
     * Runs after every write: a category that has just gone over its budget speaks up
     * once this month. A permission the app does not have turns into one question on
     * the screen, and nothing at all if the user says no.
     */
    private fun checkAlerts() {
        viewModelScope.launch {
            // The home screen is another process: after a write it has to be told.
            runCatching { homeWidget.refresh() }
            runCatching { checkBudgetAlerts() }.onSuccess { outcome ->
                if (outcome == BudgetAlertOutcome.NEEDS_PERMISSION && !askedForNotifications) {
                    askedForNotifications = true
                    permissionFlow.value = true
                }
            }
        }
    }

    fun dismissError() {
        errorFlow.value = null
    }

    /** Runs a write in the view model scope and surfaces any rejection to the screen. */
    private fun submit(
        failure: UiError,
        write: suspend () -> Result<*>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            write()
                .onSuccess { onSuccess() }
                .onFailure { errorFlow.value = failure }
        }
    }

    private fun budgetState(
        budgets: List<MonthlyBudget>,
        category: Category,
        spentMinor: Long,
        money: (Long) -> String
    ): BudgetUiState? = budgets.firstOrNull { it.category == category }?.let { budget ->
        val remainingMinor = budget.amountMinor - spentMinor
        BudgetUiState(
            limitMinor = budget.amountMinor,
            limitFormatted = money(budget.amountMinor),
            remainingFormatted = money(abs(remainingMinor)),
            // SetBudgetUseCase refuses anything that is not positive, so this cannot divide by zero.
            spentFraction = (spentMinor.toFloat() / budget.amountMinor).coerceIn(0f, 1f),
            isOverBudget = remainingMinor < 0L
        )
    }

    private fun breakdownOf(
        totals: List<CategoryTotal>,
        money: (Long) -> String
    ): List<CategoryBreakdownItem> {
        val periodTotalMinor = totals.sumOf { it.totalMinor }
        if (periodTotalMinor <= 0L) return emptyList()
        return totals.map { total ->
            val share = total.totalMinor.toFloat() / periodTotalMinor
            CategoryBreakdownItem(
                category = total.category,
                totalFormatted = money(total.totalMinor),
                shareFraction = share.coerceIn(0f, 1f),
                shareLabel = "${(share * 100).roundToInt()}%"
            )
        }
    }

    /**
     * Amounts are stored in pounds. With another currency on screen they are converted
     * with the rate the app has, and with no rate at all they stay pounds, labelled as
     * pounds, rather than wearing a currency they were never converted into.
     */
    private fun formatIn(currency: Currency, rate: ExchangeRate?, minor: Long): String = when {
        currency == Currency.EGP -> MoneyFormatter.format(minor, currency.code)
        rate != null -> MoneyFormatter.format(
            (minor * rate.perEgp).roundToLong(),
            currency.code
        )
        else -> MoneyFormatter.format(minor, Currency.EGP.code)
    }

    private fun rateState(currency: Currency, rate: ExchangeRate?): RateUiState? {
        if (currency == Currency.EGP) return null
        if (rate == null) {
            return RateUiState(perEgp = "", code = currency.code, date = "", hasRate = false)
        }
        val date = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
            .format(Date(rate.providerUpdatedAtMillis))
        return RateUiState(
            perEgp = String.format(Locale.US, "%.4f", rate.perEgp),
            code = currency.code,
            date = date,
            hasRate = true
        )
    }
}
