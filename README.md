# Fils

An offline-first expense tracker for Android. Everything lives on the device: no account, no network calls, no analytics. Add an expense and the month total updates everywhere, including the home-screen widget.

Built as a portfolio project, one real change at a time, with every push built and tested in CI.

## Stack

- **Kotlin 2.0** and **Jetpack Compose** with Material 3
- **MVVM** over a small clean-architecture split: `ui` -> `domain` -> `data`
- **Room** for local storage, with a DAO that exposes `Flow`
- **Hilt** for dependency injection
- **Coroutines and Flow** for async work and observable state
- **Glance** for the home-screen widget
- **JUnit** unit tests for the domain layer and the view model
- **GitHub Actions** builds the debug APK and runs the unit tests on every push

## Project layout

```
app/src/main/java/com/markeskanderebied/fils/
  core/         money formatting and parsing
  data/         Room entities, DAO, database, repository implementation
  di/           Hilt modules
  domain/       models, repository interface, use cases
  ui/           Compose screens, view model, theme
  widget/       Glance widget and its Hilt entry point
```

The dependency rule points inwards: `domain` knows nothing about Room, Compose or Android. That is what makes the use cases and the view model testable on the JVM without a device.

## Money is stored in minor units

Amounts are `Long` piastres, never `Double`. Formatting and parsing live in `MoneyFormatter` so a running total never picks up a rounding error.

## Build

```bash
./gradlew assembleDebug      # debug APK
./gradlew testDebugUnitTest  # unit tests
```

Requires JDK 17 and the Android SDK with compileSdk 35.

## Roadmap

- [x] Room-backed expense list with add and delete
- [x] Month total and home-screen widget
- [ ] Edit an existing expense
- [ ] Category breakdown for the current month
- [ ] Monthly budget with a progress bar
- [ ] CSV export
- [ ] Instrumented tests for the DAO
