---
name: kotlin-android-engineering
description: Use when writing, refactoring or reviewing Kotlin code for this Android app — architecture (layers, modules, MVVM/UDF), ViewModels, coroutines and Flow, dependency injection with Hilt, Room/DataStore persistence, Gradle version catalogs, error handling, and idiomatic Kotlin. Trigger on any new feature, class, repository, use case, ViewModel, Gradle change, or "how should I structure this" question.
---

# Kotlin & Android Engineering

Follow the official Android "Guide to app architecture" with unidirectional data flow (UDF). When in doubt, choose the option that is easiest to test.

## 1. Architecture

```
:app                 – Application, MainActivity, NavHost, DI wiring only
:core:model          – plain Kotlin data classes (no Android deps)
:core:data           – repositories, data sources (BT, network, DB)
:core:database       – Room entities/DAOs
:core:datastore      – Proto/Preferences DataStore
:core:designsystem   – theme, tokens, reusable Compose components
:core:ui             – shared screen-level composables
:feature:<name>      – one module per feature (screen + ViewModel)
```

Layers and rules:
- **UI layer** (Composable + ViewModel) → **Domain** (optional use cases) → **Data** (repositories → data sources).
- Dependencies point inward only. `feature` modules never depend on each other; share through `core`.
- Repositories are the **single source of truth**, expose `Flow<T>`, and hide where data comes from.
- Models crossing layer boundaries are immutable (`data class` with `val`, `List` not `MutableList`).
- Keep `:core:model` and domain code pure Kotlin so it unit-tests on the JVM.

## 2. ViewModel pattern (UDF)

```kotlin
data class LiveDataUiState(
    val isConnected: Boolean = false,
    val rpm: Int? = null,
    val error: UserMessage? = null,
)

sealed interface LiveDataEvent {
    data object Connect : LiveDataEvent
    data class SelectPid(val pid: Pid) : LiveDataEvent
}

@HiltViewModel
class LiveDataViewModel @Inject constructor(
    private val repo: VehicleRepository,
) : ViewModel() {

    val uiState: StateFlow<LiveDataUiState> = repo.liveData()
        .map { LiveDataUiState(isConnected = true, rpm = it.rpm) }
        .catch { emit(LiveDataUiState(error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LiveDataUiState())

    fun onEvent(event: LiveDataEvent) { /* ... */ }
}
```

- Expose **one** `StateFlow<UiState>`; never expose `MutableStateFlow`.
- Use `SharingStarted.WhileSubscribed(5_000)` so work stops when UI is gone but survives rotation.
- One-off effects (navigation, snackbars): model them as state that the UI consumes and clears, not `SharedFlow` fire-and-forget (events can be lost).
- ViewModels never hold `Context`, `View`, `Activity` or Composable references.

## 3. Coroutines & Flow

- Inject dispatchers (`@IoDispatcher CoroutineDispatcher`) — never hardcode `Dispatchers.IO` in classes; tests replace them.
- Make suspend functions **main-safe**: the callee switches with `withContext(io)`, not the caller.
- Use `viewModelScope` / `lifecycleScope`; never `GlobalScope`. App-wide work uses an injected `@ApplicationScope CoroutineScope`.
- Don't catch `CancellationException` (rethrow it, or use `runCatching` carefully and rethrow).
- Collect in UI with `collectAsStateWithLifecycle()` (Compose) or `repeatOnLifecycle(STARTED)`.
- Cold streams for data (`flow {}`, `callbackFlow {}` with `awaitClose {}`); `StateFlow` for state.
- Use `flowOn`, `conflate`, `debounce`, `distinctUntilChanged` deliberately for high-frequency sensor data.

## 4. Idiomatic Kotlin

- Prefer `val`, immutable collections, expression bodies, and `when` over `if` chains.
- Model closed sets with `sealed interface` / `enum class`; make `when` exhaustive (no `else` on sealed types).
- Use `Result`-like sealed types for domain errors instead of throwing across layers.
- Avoid `!!`. Use `?.let`, `?:`, `requireNotNull(x) { "why" }`, or early return.
- Scope functions: `apply` for config, `also` for side effects, `let` for nullable mapping, `run`/`with` sparingly.
- Use `@JvmInline value class` for typed IDs/units (`value class Kph(val v: Int)`).
- Extension functions for readable helpers, but keep them close to where they're used (no giant `Utils.kt`).
- Name things by intent; follow the Kotlin coding conventions (ktlint/detekt enforce it).

## 5. Dependency injection (Hilt)

- `@HiltAndroidApp` on Application, `@AndroidEntryPoint` on Activity, `@HiltViewModel` on ViewModels.
- Bind interfaces with `@Binds` in `@Module @InstallIn(SingletonComponent::class)` abstract classes.
- Scope only what must be shared (`@Singleton` for repositories / BT connection manager).
- Constructor injection everywhere; avoid field injection except in Android framework classes.

## 6. Persistence

- **Room** for structured data (trip logs, DTC history). DAOs return `Flow` for observation, `suspend` for one-shot. Write migrations and export schemas (`room.schemaLocation`); test them with `MigrationTestHelper`.
- **DataStore** (Proto preferred) for settings. Never use `SharedPreferences` for new code.
- Heavy/deferrable background work → **WorkManager**.

## 7. Gradle & build

- Use a **version catalog** (`gradle/libs.versions.toml`) and the Compose/Firebase **BOMs**.
- Put shared build logic in **convention plugins** (`build-logic/`), not copy-pasted `android {}` blocks.
- Kotlin DSL (`*.gradle.kts`), KSP instead of kapt, configuration cache and build cache enabled.
- Set `compileSdk`/`targetSdk` to the latest stable; choose `minSdk` deliberately (document why).
- Release builds: `isMinifyEnabled = true`, `isShrinkResources = true`, keep rules for reflection-based libs, Baseline Profiles for startup.
- Add `ktlint` (or `spotless`), `detekt`, and Android Lint with `warningsAsErrors` on CI.

## 8. Error handling & logging

- Map exceptions to domain errors at the data boundary; UI shows `UserMessage` strings from resources.
- Use Timber (or a thin logger interface); no `println`/`Log` in production paths; never log PII or VINs in release.
- Crash/ANR reporting in release builds; StrictMode in debug.

## 9. Security & permissions

- Request runtime permissions at the moment of use with a rationale (`rememberLauncherForActivityResult`).
- No secrets in source; use `local.properties`/CI secrets + `BuildConfig` fields, and assume anything in the APK is public.
- `android:exported` set explicitly on every component; minimal permissions; network security config disallows cleartext.
- Use `EncryptedFile` / Keystore for sensitive data.

## Checklist before finishing a change
- [ ] Layers respected; no Android types in domain/model
- [ ] State is immutable, exposed as `StateFlow`
- [ ] Dispatchers injected, main-safe suspend funcs
- [ ] Unit tests for ViewModel/repository logic (see `android-testing` skill)
- [ ] `./gradlew lint detekt ktlintCheck testDebugUnitTest` passes
