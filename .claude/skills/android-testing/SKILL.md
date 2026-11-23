---
name: android-testing
description: Use when writing or planning tests for this Android/Kotlin app — JVM unit tests for ViewModels, repositories and parsers, coroutine/Flow testing with Turbine, fakes vs mocks, Room and DataStore tests, Compose UI tests, screenshot tests, instrumented tests, and CI test setup. Trigger on "write tests", "add coverage", a bug fix (add a regression test), or any new logic.
---

# Android Testing

Test pyramid: many fast JVM unit tests → fewer integration tests → few instrumented/E2E UI tests.

## Tooling
- JUnit 4/5, `kotlinx-coroutines-test`, **Turbine** (Flow), **Truth** or AssertK, **MockK** only where fakes are impractical.
- Robolectric for Android-framework code on the JVM.
- Compose: `ui-test-junit4` (`createComposeRule`), screenshot tests (Roborazzi / Paparazzi / Compose Preview Screenshot Testing).
- Hilt testing (`@HiltAndroidTest`, `@TestInstallIn`) to swap real modules for fakes.
- Gradle Managed Devices for instrumented tests on CI.

## Rules
- **Prefer fakes over mocks**: write `FakeVehicleRepository : VehicleRepository` backed by `MutableStateFlow`. Put shared fakes in a `:core:testing` module.
- Test behavior through public APIs, not private implementation.
- One concept per test; name tests `givenX_whenY_thenZ` or backtick sentences.
- Every bug fix ships with a failing-first regression test.
- Never use `Thread.sleep`; control time with `TestScope`/`advanceTimeBy`/`advanceUntilIdle`.

## Coroutines
```kotlin
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(d: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(d: Description) = Dispatchers.resetMain()
}

@get:Rule val mainRule = MainDispatcherRule()

@Test fun `emits rpm when connected`() = runTest {
    val repo = FakeVehicleRepository()
    val vm = LiveDataViewModel(repo)
    vm.uiState.test {
        assertThat(awaitItem().rpm).isNull()
        repo.emit(LiveData(rpm = 2450))
        assertThat(awaitItem().rpm).isEqualTo(2450)
    }
}
```
- Inject `TestDispatcher`s into classes that take dispatchers.
- For `stateIn(WhileSubscribed)` flows, collect (Turbine or `backgroundScope.launch { collect {} }`) so they're active.

## What to test here
- **Protocol parsing** (OBD-II PIDs, DTC decoding, ELM327 responses): exhaustive table-driven unit tests with real captured responses, including malformed input, `NO DATA`, `?`, `SEARCHING...`, multi-frame responses. This is the highest-value test suite.
- ViewModels: state transitions for each event, error mapping.
- Repositories: caching, reconnect logic, using fake transports.
- Room: DAO tests with in-memory DB; migration tests.
- Compose: semantics-based tests (`onNodeWithText`, `onNodeWithContentDescription`), not pixel coordinates; screenshot tests for design-system components in light/dark/large-font.

## CI
- `./gradlew testDebugUnitTest lint detekt` on every PR; instrumented tests on managed devices nightly or on merge.
- Track coverage with Kover; aim for high coverage on parsing/domain, don't chase it on UI glue.
