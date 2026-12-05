# Open-Car-Diag

An open-source Android app for car diagnostics over OBD-II, using a Bluetooth ELM327-compatible adapter. It is built first for Iranian cars (Iran Khodro, SAIPA, Pars Khodro and others), so the UI is in Persian and right-to-left.

> **Status: early development (v0.1.0).** It works against the built-in demo vehicle and has been tested on an emulator. It has **not** yet been tested with a real adapter or a real car.

## Features

- **Connection**
  - Connects to a paired Bluetooth Classic (SPP) ELM327 adapter.
  - Has a demo vehicle, so the app can be tried without a car.
  - Can start from a chosen ECU profile (Bosch M7.9.7, Siemens C1x/CR3, Bosch ME7.4.4/ME7.4.9/ME17, Sagem S2000/SL96, Valeo J34P/J35, …). Otherwise it falls back to a protocol search order tuned for Iranian cars.
- **Live data**
  - Dashboard of the values the car reports: RPM, speed, coolant temperature, voltage, load, throttle, fuel trims, MAF, O₂ sensor and more.
  - Tap a tile for a live chart.
  - Choose which tiles are shown and in what order.
  - Only visible values are polled, which matters on slow K-Line links.
- **Trouble codes**
  - Reads stored and pending DTCs, the MIL status and the VIN. Codes come with Persian descriptions.
  - **Freeze frame** (mode 02): the engine conditions the ECU saved when the fault was set.
  - Clearing codes asks for explicit confirmation first.
- **Raw adapter log**
  - Records every command and answer with timings, including timeouts and late answers.
  - Can be shared as a text file for bug reports.
  - VIN answers are masked down to the manufacturer prefix (WMI). The adapter's name and address are never written, and nothing goes to Logcat.
- **Other**
  - OBD port location guide.
  - Light and dark themes.
  - Landscape and tablet layouts with a navigation rail.

## Safety

- The app is **read-only by default**. The only write action is clearing trouble codes, and it needs explicit confirmation.
- **Do not use the app while driving.** Have a passenger operate it, or use it while parked.

## Project structure

| Module | What it contains |
|---|---|
| `core/obd` | Pure Kotlin/JVM:<br>• ELM327 session (serialized commands, timeouts, resync)<br>• OBD-II PID and DTC decoding, freeze frame<br>• Iranian ECU catalog<br>• demo vehicle<br>• raw traffic log |
| `app` | Android app with Jetpack Compose and Material 3:<br>• connect, live-data and trouble-code screens<br>• Bluetooth transport<br>• DataStore settings<br>• log sharing through a FileProvider |
| `features/` | Research notes (in Persian): diagnostic features, vehicles, ECUs and protocols for Iranian cars, roadmap and sources |
| `config/detekt` | Static analysis configuration |

## Tech stack

- **Language and build:** Kotlin 2.5, Gradle Kotlin DSL with a version catalog, AGP 9.5.
- **UI:** Jetpack Compose (BOM) and Material 3.
- **Concurrency and storage:** Coroutines and Flow; DataStore for settings.
- **Android versions:** minSdk 26 (Android 8.0), targetSdk 37.
- **Tests:** JUnit, Truth, kotlinx-coroutines-test.
- **Quality:** Spotless (ktlint), detekt, Android Lint.

## Building

You need JDK 17+; Android Studio's bundled JBR works. You also need the Android SDK.

```powershell
./gradlew :app:assembleDebug
```

To install on a connected device or emulator:

```powershell
./gradlew :app:installDebug
```

## Checks

All of these must pass before a change is done, and Lint must report zero findings:

```powershell
./gradlew spotlessCheck detekt lint testDebugUnitTest :core:obd:test
```

Run `./gradlew spotlessApply` to fix formatting.

## Permissions

- **Android 12 and newer:** only `BLUETOOTH_CONNECT`, to connect to an already-paired adapter.
- **Android 11 and older:** only `BLUETOOTH`.

The app does not scan for devices and does not need location.

## Contributing

- Keep commits small and focused.
- Every bug fix should come with a regression test.
- Protocol parsing should be table-tested.
- Project conventions are in [CLAUDE.md](CLAUDE.md).
- Real-car traffic logs are especially welcome: use **Share raw adapter log** in the app. They are the best way to confirm how each Iranian ECU behaves.

## License

[MIT](LICENSE)
