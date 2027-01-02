# Fils

[![Android CI](https://github.com/markeskanderebied/Fils/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/markeskanderebied/Fils/actions/workflows/android.yml)

An offline-first expense tracker for Android. Everything lives on the device: no account, no network calls, no analytics. Add an expense and the month total updates everywhere, including the home-screen widget.

Built as a portfolio project, one real change at a time, with every push built and tested in CI.

## Download

The latest build is on the [releases page](https://github.com/markeskanderebied/Fils/releases/latest). Download `fils-1.1.0-debug.apk`, open it on the phone and allow installing from this source when Android asks.

It is the APK the CI run builds and tests, and it is **debug-signed**: that is what lets it install without a Play Store listing. Android shows the "unknown source" prompt once, and Play Protect may ask to scan it. It needs Android 7 or newer, and there is no account, no sign-up and nothing to configure before the list appears.

## Screenshots

| The month | Adding an expense |
| --- | --- |
| <img src="docs/screenshots/01-month.png" width="300" alt="The month view: total, the chart of spending per category, and expense rows"> | <img src="docs/screenshots/02-add-expense.png" width="300" alt="The New expense dialog over the list"> |

| A month with nothing in it | The same month in dark mode |
| --- | --- |
| <img src="docs/screenshots/03-empty-month.png" width="300" alt="An empty past month, saying so and offering the way back"> | <img src="docs/screenshots/04-dark.png" width="300" alt="The month view on a phone set to dark mode"> |

| Settings: the currency and the theme | |
| --- | --- |
| <img src="docs/screenshots/06-settings.png" width="300" alt="The settings screen with currency and theme choices"> | |

The pictures are taken on the emulator by `ScreenshotTest` during the CI run and uploaded as the `screenshots` artifact of that run, so they show the app as the tests last saw it rather than a mockup. The month picture carries the per-category chart, which the app draws itself with Compose Canvas. The dark one comes with a check on the pixels: if the screen is not actually dark, the job fails. They are captured with the app's own palette on purpose; on a real phone running Android 12 or newer, the colours follow the wallpaper instead.

## What it does

- Add an expense with a name, an amount in EGP and a category.
- Tap any row to edit it. The dialog opens prefilled, keeps the original date, and saves over the same row.
- Delete an expense from its row, behind a confirmation, and Undo on the snackbar puts it back exactly as it was.
- Step through months with Prev and Next above the card. Next stops at the current month, and the budget line only appears on the current month, because budgets are monthly.
- The current month's total and expense count sit at the top of the list and follow every change.
- Filter the month by category with the chips under the total. The card then shows that category's total and count, and All brings the whole month back.
- Search the month by title or note from the box above the chips. It composes with the category filter, and the card switches to "Matching this month" so the number under it describes what you are looking at.
- Above the list, a small bar chart splits the month by category: each category with its total and its share, biggest first. It steps aside while a category filter is on.
- Set a monthly budget per category from that filtered card. The card grows a progress bar and tells you what is left of the budget, and turns red with the amount you are over once you pass it. Saving an empty amount removes the budget.
- Pick any window with Range in the top bar: the list, the card, the chart and the export all follow it, and Back to this month returns to the current month. Budgets are monthly, so they only show while the current month is on screen.
- Export from the menu in the top bar: Export this month writes the period as a CSV and opens the share sheet with it attached, so it can go to mail, Drive or a spreadsheet.
- Export everything to a file asks where to save it and writes the whole history there as one CSV, from the first expense to the last.
- Import from a file reads a CSV in that same format back in and adds the rows you do not have yet. It tells you what it did, and a row that is already stored is skipped rather than doubled.
- Turn on Repeat monthly in the editor and the expense comes back on its own: WorkManager posts the next one on its day even if the app has been closed, a repeat is marked in the list, and switching the repeat off (in the same editor) stops it.
- Go over a category's budget and the app tells you once: a notification on the channel of its own, at most once per category per month, never once per expense. Android 13 and newer asks for the notification permission the first time an alert is due, and a no means the app simply stops telling you.
- Pick a currency other than EGP and the amounts are converted with a daily rate from currency-api: the summary says what one pound buys and the day the rate is from, and with no network it keeps the rate it already has and still says which day that was.
- The home-screen widget shows the month total and the category that took the biggest bite, so the home screen answers "how much, and on what" without opening the app.

## Try it

The first launch seeds five sample expenses for the current month, so the list, the total and the widget have something to show instead of an empty screen. They are ordinary rows: edit or delete them. Seeding runs once, when the database file is created.

```bash
git clone https://github.com/markeskanderebied/Fils.git
cd Fils
./gradlew assembleDebug       # debug APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest   # JVM unit tests
```

Requires JDK 17 and the Android SDK with compileSdk 35. To run it on a device or emulator, open the folder in Android Studio and press Run.

## Stack

- **Kotlin 2.0** and **Jetpack Compose** with Material 3
- **MVVM** over a small clean-architecture split: `ui` -> `domain` -> `data`
- **Room** for local storage, with a DAO that exposes `Flow`
- **Hilt** for dependency injection
- **Coroutines and Flow** for async work and observable state
- **Glance** for the home-screen widget
- **JUnit** unit tests for the domain layer and the view model
- **GitHub Actions** builds the debug APK, runs the unit tests, and runs the instrumented tests on an emulator

## Project layout

```
app/src/main/java/com/markeskanderebied/fils/
  core/         money formatting and parsing
  data/         Room entities, DAOs, database and migration, demo data, repositories
  di/           Hilt modules
  domain/       models, repository interface, use cases
  ui/           Compose screens, view model, theme
  widget/       Glance widget and its Hilt entry point
```

The dependency rule points inwards: `domain` knows nothing about Room, Compose or Android. That is what makes the use cases and the view model testable on the JVM without a device.

## Architecture

Three layers, and the dependencies only ever point one way: `ui` knows `domain`, `domain` knows nothing but its own interfaces, and `data` implements those interfaces.

```
ui/          Compose screens, view models, theme, widget rendering
domain/      models, use cases, repository interfaces, BudgetNotifier, HomeWidgetRefresher
data/        Room entities and DAOs, repository implementations, HTTP rate source, notifications
core/        formatters and parsers with no Android in them (money, CSV, dates, search patterns)
```

**One screen, one flow.** The list is the whole pattern in one place:

1. Room holds the rows. `ExpenseDao` answers with `Flow`s, one query per question the screen asks: the filtered rows, their total, the per-category totals, the budgets.
2. `ExpenseRepository` maps entities to domain models and hands the flows up. Nothing above it knows Room exists.
3. `ExpenseListViewModel` combines the window, the filters, the currency and its rate into one `uiState`. Every value on screen is derived in that one place, so the card, the count, the chart and the rows cannot describe different data.
4. A write goes back the other way: the screen calls a use case, the use case writes through the repository, and the same flows bring the result back to the screen. There is no manual refresh anywhere.

The rest of the app follows the same shape: the widget reads the same repository flows and is told to redraw after a write, the recurring worker calls a use case through a Hilt entry point, and the budget alert runs after every write from the view model.

**What I would do next**, in the order I would do it:

- **Sync and a second device.** Everything is local by design, which is also the biggest limitation: two phones cannot share a budget. That means a server, conflict rules and a sync engine, which is a project of its own and the reason this one is honest about being offline-first.
- **Multiple accounts or workspaces.** One person, one currency, one list. Everything downstream of `Settings` assumes that.
- **More than one conversion source, and historical rates.** The app converts at today's rate with no history, so a past month is shown at today's price. Real reporting needs a rate per day, stored per day, and a second provider to compare against.
- **A widget per category.** The choice is stored once for the app because Glance 1.1.1 does not expose a widget's own id; upgrading Glance or moving to a `stateDefinition` would let each placed widget differ.
- **Import that knows what a duplicate is.** Rows are matched on title, amount, category and day, which is a heuristic. A stable id in the CSV would make it exact.
- **Scale.** A month at a time keeps the queries small; a year view or a full-history search would need paging.

## Design notes

**Money is stored in minor units.** Amounts are `Long` piastres, never `Double`, so a running total never picks up a rounding error. `MoneyFormatter` owns formatting, parsing, and the plain text an edit dialog needs.

**One set of rules for a draft.** `AddExpenseUseCase` and `UpdateExpenseUseCase` share the same validation, so the two paths can never disagree about what a usable expense looks like.

**The screen shows one window at a time.** The list and the card read the same half-open window, so the rows you see and the total you see always describe the same set. Prev and Next move that window a month at a time, and Range replaces it with any two dates.

**The window is a flow, not a field.** `period` is a `MutableStateFlow<MonthRange>`, and the rows, the total and the per-category totals are `flatMapLatest` over it. Picking another range swaps all three at once, so the list, the card and the chart can never describe different windows.

**Filtering is a query, not a pass over the list.** The category and the search text are part of the same `WHERE` clause that picks the window, so the rows and the total on the card come back from one query and cannot disagree about what is on screen. The search is a `LIKE` over the title and the note, and `SearchPattern` escapes the user's own `%`, `_` and backslash so typing them means the character, not "match anything". The per-category totals stay unfiltered by the search, which is what keeps a budget honest while you are searching inside it.

**The CSV is a formatter, not a screen.** `ExpenseCsv` turns a list of expenses into text and reads it back, and nothing else: ISO dates, amounts as plain decimals, and quotes around anything containing a comma, a quote or a newline. Sharing a month writes that text to the cache and hands it to the share sheet through a `FileProvider`; exporting everything writes it straight to the document the user picked. A row that will not parse is counted and left out rather than guessed at.

**A duplicate is the same expense, not the same text.** `ImportExpensesUseCase` compares a row to what is already stored on title, amount, category and day, ignoring the time of day, because a file written on another phone will not agree with this one to the millisecond. That makes importing the same file twice a no-op instead of a doubled month, and it still lets the same coffee on two different days count twice.

**The widget is configurable, and it is somebody else's process.** Placing it opens a small screen that asks whether it should watch the whole month (the default) or one category; the choice is stored per widget id in the app's preferences, so two widgets can watch two categories. It redraws when the app writes, because `HomeWidgetRefresher` tells Glance to update every placed widget after a save, and it refreshes itself once a day through the app widget's own update period. It takes the exchange rate the same way the list does, so the home screen and the list never disagree about the number.

**A rate is fetched once a day and never blocks the screen.** `RefreshExchangeRatesUseCase` asks currency-api for one pound in the currency on screen, at most once a day, and stores it in an `exchange_rates` row (database version 5). The line under the total shows the provider's own date for the rates, not the moment the app fetched them, because a rate that is three days old is a different fact from one that is three minutes old. A failed fetch is not an error the user has to clear: the cached rate stays and keeps its date, and with no rate at all the amounts stay in pounds rather than wearing a currency they were never converted into.

**Why currency-api, and not the obvious three.** frankfurter.app cannot do it at all: its rates are the ECB reference set, which has no Egyptian pound. open.er-api.com looks right, is keyless and quotes EGP, but on 31 December 2026 its free endpoint was still serving rates dated 31 August 2026 with a next update of 1 September, so the honest label would have sat on top of a four-month-old number. currency-api is keyless, quotes EGP, dates every answer, and is served from two hosts, so the app reads `latest.currency-api.pages.dev` first and `cdn.jsdelivr.net/npm/@fawazahmed0/currency-api` as the mirror. A provider that goes stale is a worse failure than one that is down, so nothing else is kept as a fallback.

**A repeat is a row that hands the flag on.** `PostRecurringExpensesUseCase` reads the expenses marked as repeating and steps each one a month forward until it reaches today, so a phone that was off for two months gets both months, oldest first, and a bad row cannot loop more than twelve times. The newest occurrence is the one that carries the flag, which means "stop repeating" is one column on one row rather than a second table to keep in step. The schedule is WorkManager's: a daily check that survives reboots, plus one run when the app starts, so the day itself does not have to be a day the app was opened. `Calendar.add` does the clamping, so the 31st lands on the 28th in February.

**An alert is a record, not a countdown.** `CheckBudgetAlertsUseCase` runs after every write and asks three questions about each budget: is the category over it, has this category already spoken this month, and will Android let the app post. The answer to the second lives in a `budget_alerts` row keyed by category and month, so a third expense in an overspent category is silent and the next month starts clean. When the permission is missing the alert is not recorded, so it still arrives once the user allows notifications. The Android side is one interface, `BudgetNotifier`, which keeps the rule testable without a phone.

**The chart is a Canvas, not a library.** `MonthlyChart` draws one rounded column per category with `drawRoundRect`, sized against the biggest category in the month, and takes its colours from the theme so it follows light, dark and the wallpaper palette. The amounts beside it are the strings the view model already formatted in the user's currency, so changing the currency changes the chart too. `chartBars` is a plain function, so the sizing is unit-tested without an emulator.

**The breakdown is a GROUP BY, not a loop over the list.** SQLite returns one row per category, biggest first, and the screen only turns those numbers into bars. The bars are plain Compose boxes filled to a fraction, so there is no chart dependency to carry.

**Budgets are a table, not a preference.** A category has at most one budget, so the category is the primary key and saving twice replaces the row. That is database version 2, with a 1 -> 2 migration that only creates the new table; Room validates the result the first time an existing install opens it.

**One dialog for add and edit.** `ExpenseEditorDialog` takes an optional initial expense. Pass null to add, pass a row to edit; an edit keeps the stored date, a new expense is stamped with the current time.

**Settings are two preferences, not a screen of state.** The currency and the light/dark/system choice live behind `SettingsRepository`, backed by the app's preferences file, and both are read as a flow: the theme wraps the whole app, the currency reaches the list through its view model, and the widget reads the same flow so the home screen counts in the same currency as the list. Nothing is saved by a button; a tap is the save.

**Two languages, one set of words.** Every string the app shows lives in `strings.xml`, with `values-ar` beside it, and dates and month names follow the phone's locale. The view model never writes a sentence: it says what the card is counting and which kind of failure happened, and the screen turns that into the words of whichever language the phone is in. Arabic also flips the layout, because Compose takes its direction from the same configuration.

**The list is usable without looking.** Every control says what it does: the month arrows read "Previous month" and "Next month", a row's delete button says "Delete Coffee at 30 North" rather than a bare "Delete", and the widget reads as one sentence instead of three loose labels. Touch targets are at least 48dp, and `AccessibilityTest` checks those descriptions and sizes on the emulator, so a regression fails the build.

**Colour follows the phone.** Both a light and a dark scheme are declared, and from Android 12 the wallpaper supplies the palette through Material You; older phones and anyone who turns dynamic colour off get the app's own green. The window theme has a night variant too, so a dark-mode launch never flashes white before Compose draws. The emulator test takes a dark screenshot and fails if the pixels are not dark, which is how the dark theme is checked rather than assumed.

**Empty and broken are different screens.** A window with no rows says which window it is and offers the way out of whatever filter emptied it, so a quiet past month never reads like a broken one. A read that throws never leaves a spinner behind: the window shows what went wrong and a Try again button, and the failed read ends the flow instead of hiding it.

**Writes go through the view model.** `ExpenseListViewModel` runs every write and turns a rejection into the message the screen shows, so the UI never decides what is valid.

## Tests

`./gradlew testDebugUnitTest` runs, on the JVM:

- `MoneyFormatterTest` - formatting, parsing, and the editable round trip
- `ExpenseFormValidationTest` - the editor's field messages: an unreadable or non-positive amount speaks up while typing, an empty one only on Save, and a blank name only after a save attempt
- `MonthBoundsTest` - the half-open month window, including February
- `AddExpenseUseCaseTest` / `UpdateExpenseUseCaseTest` - validation, trimming, and that an edit leaves other rows untouched
- `SettingsViewModelTest` - the stored currency and theme come back, and each choice moves only its own setting
- `ExpenseListViewModelTest` - add, edit and delete each move the list and the month total, the category filter narrows both, a budget shows what is left or how far over it is, the breakdown splits the month by category, a rejected draft surfaces an error, and a read that throws becomes an error state that Try again clears
- `SetBudgetUseCaseTest` - a budget has to be positive, setting it twice replaces it, clearing touches one category
- `BudgetDaoTest` - the budgets table against real SQLite: insert, upsert over the same category, delete one
- `MigrationTest` - a version 4 database upgrades to version 5 with its expenses intact and the rate cache ready, a version 3 database upgrades to version 4 with its expenses intact and the repeat flag off, a version 1 database upgrades to version 2 with its expenses intact and the budgets table ready, and a version 2 database upgrades to version 3 with its budgets intact and the alert record ready
- `ExpenseDaoTest` - the DAO against a real in-memory SQLite database: the month window, newest first, the per-category GROUP BY, update, delete, the whole history oldest first, a batch insert that hands back its ids, and the filtered query: one category of the window, a search over titles and notes whatever the case, a `%` in the search kept literal, a category and a search narrowing together, and a filtered total that equals the sum of the rows it returns
- `ExpenseDaoInstrumentedTest` - the same queries on an emulator, where the SQLite build and the generated Room code are the ones users run, including the filtered query and its total
- `AccessibilityTest` - on the emulator: every delete button names its expense, the month arrows say which way they go, and the chips, the add button and the delete button are at least 48dp tall
- `ScreenshotTest` - on that same emulator, opens the list, the add dialog, an empty month, the same list in dark mode and the settings screen, fails if any of them does not render or if the dark screen comes out light, and saves the pictures for the README
- `RestoreExpenseUseCaseTest` - undo brings the row back with its id, amount, note and date
- `WidgetSummaryTest` - the widget's total and top category, including an empty month, and the one sentence it reads out to a screen reader
- `PeriodLabelsTest` - a window reads as two dates, a month reads as its name and year, and a window spanning two years carries the year
- `RefreshExchangeRatesUseCaseTest` - pounds need no rate, a missing rate is fetched and stored, today's rate is not fetched again, yesterday's is, a failed fetch keeps the cached rate and its date, and a failed first fetch leaves nothing behind
- `ExchangeRateJsonTest` - the provider's answer is read strictly: the rate and its own date, a currency the answer does not carry, an error answer, an answer with no date, and rubbish are all refused
- `WidgetConfigTest` - a widget that was never set up watches the whole month, a choice belongs to its own widget id, and choosing the whole month again clears it
- `WidgetSummaryTest` - the widget's total and top category, an empty month, the one sentence it reads out, a widget watching one category, and the rate applied the same way as the list
- `ExchangeRateDaoTest` - the rate cache against real SQLite: nothing for a currency with no rate, both dates kept, and a newer rate replacing the older one
- `PostRecurringExpensesUseCaseTest` - a repeat posts on its day and not before, only the newest occurrence stays marked, two missed months post both oldest first, the 31st lands on the last day of a short month, an ordinary expense is left alone, and stopping a repeat stops the posting
- `CheckBudgetAlertsUseCaseTest` - a category over its budget speaks up once, a second expense in the same month is silent, the next month can speak again, spending under or exactly at the budget says nothing, two categories are two alerts, and without the permission nothing is posted or recorded until it is granted
- `BudgetAlertDaoTest` - the alert record against real SQLite: nothing on a fresh database, a row remembered for its category and month only, and the same alert twice still one row
- `ChartBarsTest` - the month chart's columns: the biggest category fills the frame, a tiny share still draws, an empty or all-zero month draws nothing, and the order is kept
- `SearchPatternTest` - the search text becomes a `LIKE` pattern: spaces trimmed, a blank query matching everything, and `%`, `_` and backslash escaped so they stay characters
- `ExpenseCsvTest` / `BuildMonthCsvUseCaseTest` - the CSV header, ordering, amount and date formats, quoting, and that only the requested month is exported
- `ExpenseCsvParseTest` - a written file reads back as the same expenses, a note with a comma or a quote survives, the header is optional, and rows with a bad date, an unknown category or a zero amount are counted instead of guessed
- `ImportExpensesUseCaseTest` - a fresh file lands whole, importing it twice adds nothing, a row stored at another time of day is still a duplicate, a row repeated inside one file is added once, and unreadable rows are reported while the rest still land
- `DemoExpensesTest` / `SeedDemoDataTest` - seeded rows are valid, inside the month, never in the future, and a brand new database really gets them

## CI

`.github/workflows/android.yml` has two jobs:

- **Build and test** runs `assembleDebug` and `testDebugUnitTest` on every push to `main` and on pull requests. It is the fast job and it gates the push.
- **Instrumented tests on an emulator** boots an API 34 emulator, runs `connectedDebugAndroidTest` against real SQLite and real UI, and uploads the screenshots the test takes. It runs on pushes only, so a pull request stays cheap.

The badge at the top is that workflow.

## Roadmap

- [x] Room-backed expense list with add, edit and delete
- [x] Month total and home-screen widget
- [x] Demo data on first launch
- [x] Filter the month by category
- [x] Category breakdown for the current month
- [x] Monthly budget per category with a progress bar
- [x] One notification when a category goes over its budget
- [x] Monthly repeats posted by WorkManager
- [x] Daily exchange rates, cached, with the provider's date on screen
- [x] A home-screen widget you can point at one category
- [x] CSV export
- [x] Export the whole history to a file, and import it back without duplicates
- [x] Search the month
- [x] Date range on the list
- [x] Widget shows the top category
- [x] Confirm and undo for delete
- [x] Month-by-month navigation
- [x] Instrumented tests for the DAO
- [x] Screenshots in the README, captured during the CI run
- [x] Empty and error states
- [x] Dark theme, with the wallpaper's colours on Android 12 and up
- [x] Accessibility pass: descriptions, labels and 48dp touch targets
- [x] Arabic, with a right-to-left layout
- [x] Settings for the currency and the theme
