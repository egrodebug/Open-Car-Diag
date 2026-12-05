# Open-Car-Diag — Engineering Guide

Android car diagnostics app (OBD-II over Bluetooth) written in **Kotlin** with **Jetpack Compose + Material 3**.

## Project skills (in `.claude/skills/`)
Load the relevant one before working in that area:
- `kotlin-android-engineering` — architecture, ViewModels, coroutines/Flow, Hilt, Room/DataStore, Gradle
- `compose-material3-design` — UI, theming, adaptive layouts, accessibility, dashboard design
- `android-testing` — unit/Flow/Compose/screenshot tests, fakes, CI
- `obd-bluetooth-diagnostics` — Bluetooth adapters, ELM327, PIDs, DTCs, reliability, safety

## Tech stack (defaults)
- Kotlin 2.x, Kotlin DSL Gradle, version catalog (`gradle/libs.versions.toml`), KSP, convention plugins in `build-logic/`
- Jetpack Compose (BOM), Material 3, material3-adaptive, Navigation Compose (type-safe routes)
- Coroutines + Flow, Hilt, Room, Proto DataStore, WorkManager
- Testing: JUnit, kotlinx-coroutines-test, Turbine, Truth, Robolectric, Compose UI test, Roborazzi
- Quality: ktlint/spotless, detekt, Android Lint, Kover

## Core best practices
1. **Architecture**: UI → (Domain) → Data, unidirectional data flow, repositories as single source of truth, feature modules don't depend on each other.
2. **State**: immutable `UiState` exposed as one `StateFlow`; events in via `onEvent`; collect with `collectAsStateWithLifecycle()`.
3. **Concurrency**: injected dispatchers, main-safe suspend functions, structured concurrency only (no `GlobalScope`), never swallow `CancellationException`.
4. **Kotlin**: `val` and immutable collections, sealed types for closed sets, no `!!`, value classes for units/IDs.
5. **UI**: all colors/dimens/type from the design system; stateless composables with previews; light/dark, large fonts, landscape, tablets supported; accessibility (48 dp targets, contrast, TalkBack labels, never color-only status).
6. **Testing**: fakes over mocks; every bug fix gets a regression test; protocol parsing is exhaustively table-tested.
7. **Security & privacy**: least permissions, explicit `exported`, no secrets in source, no PII/VIN in release logs.
8. **Vehicle safety**: read-only by default; destructive ECU actions (clear DTCs) need explicit confirmation; don't design interactions for use while driving.
9. **Build**: R8 + resource shrinking for release, Baseline Profiles, configuration cache on.

## Before declaring work done
Today (only the pure-Kotlin `:core:obd` module exists):
```
./gradlew spotlessCheck :core:obd:test
```
Once `:app` exists, the gate becomes `./gradlew spotlessCheck detekt lint testDebugUnitTest`. All must pass. Note anything not verified on a device/emulator.

## Environment notes
- JDK: Android Studio's bundled JBR (`C:\Program Files\Android\Android Studio\jbr`); set `JAVA_HOME` to it.
- Google's Maven repository (dl.google.com) returns 404 from this network, so AGP/AndroidX can't be resolved without a VPN, proxy or mirror. Maven Central and the Gradle plugin portal work.
- Never format hex/OBD commands with locale-dependent `String.format`; use `fmt(...)` (Locale.ROOT). Persian locales print Persian digits.

## Conventions
- Package root: `com.opencardiag` (adjust once the project is created).
- Strings in `strings.xml` (no hardcoded UI text); units always displayed.
- Commits: small, focused, imperative subject line.
