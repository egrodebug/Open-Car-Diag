# Open-Car-Diag

An open-source Android app for car diagnostics over OBD-II, using a Bluetooth or Wi-Fi ELM327-compatible adapter, with a service manager that reminds you when oil, filters, brake pads, insurance and other services are due. It is built first for Iranian cars (Iran Khodro, SAIPA, Pars Khodro and others), so Persian (right-to-left, Jalali calendar) is the default language; English is also included.

> **Status: early development (v0.1.0).** It works against the built-in demo vehicle and a simulated Wi-Fi adapter, and has been tested on an emulator. It has **not** yet been tested with a real adapter or a real car.

The app has three sections: **Diagnostics**, **Services** and **Settings**.

## Features

### Diagnostics

- **Connection**
  - Connects to a paired Bluetooth Classic (SPP) ELM327 adapter.
  - Connects to a **Wi-Fi ELM327** adapter over TCP (default `192.168.0.10:35000`, editable). The socket is bound to the adapter's Wi-Fi network, which has no internet, so the phone doesn't route around it.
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
- **Inspection readiness**
  - Shows which emission readiness monitors (catalyst, O₂ sensor, EVAP, EGR and others) are complete, so you know whether the car is ready for a technical inspection, for example after codes were cleared.
- **Diagnostic report (PDF)**
  - A shareable PDF with the vehicle, protocol, VIN, MIL status, stored and pending codes with descriptions, readiness and the freeze frame. It contains the full VIN, so share it only with people you trust.
- **Raw adapter log**
  - Records every command and answer with timings, including timeouts and late answers.
  - Can be shared as a text file for bug reports.
  - VIN answers are masked down to the manufacturer prefix (WMI). The adapter's name and address are never written, and nothing goes to Logcat.
- **OBD port location guide.**

### Services (car maintenance)

- **Unlimited cars**, each with name, model, year, plate and odometer.
- **17 service types with illustrations**: engine oil, oil filter, air filter, cabin filter, fuel filter, spark plugs, brake pads, brake fluid, coolant, transmission oil, timing belt, tires, battery, wipers, technical inspection, insurance, plus custom services. Each new car gets a plan with typical intervals, and every interval can be edited or paused.
- **Next service calculated automatically**, by km, by date, or whichever comes first. Until there's enough odometer history the app uses your estimate of km per month; once your readings span two weeks it uses how much you actually drive.
- **Status at a glance**: on track, due soon or overdue, each shown with an icon and text, never colour alone. Overdue critical services (brakes, timing belt, insurance and so on) are shown in a banner at the top.
- **Service history** with date, odometer, cost, shop and notes, plus total spending. Odometer values that contradict earlier readings are rejected.
- **Smart reminders**: a daily check on the phone, at 9:00, with no internet. You get one notification when a service becomes due soon and one when it is overdue, never a daily repeat. Tapping it opens Services.
- **Jalali dates** in Persian; Gregorian in English.

### Settings

- **Appearance:** light, dark or follow the phone; five colour palettes (Turquoise, Lapis, Pomegranate, Pistachio, and the wallpaper's colours on Android 12+). Every palette is unit-tested for WCAG AA contrast.
- **Language:** phone language, Persian or English.
- **Currency** label shown next to costs (Toman by default).
- **Backup and restore:** saves every car, plan and record to a JSON file you pick with the system file picker, to move data to another phone. Restoring asks for confirmation, checks the whole file first, and changes nothing if the file is damaged or from a newer version.
- **Reminders** on or off.

### General

- **Fully offline.** No account and no server. Garage data stays in the app's private storage and is written atomically, so a crash can't corrupt it.
- Landscape and tablet layouts with a navigation rail.

## Safety

- The app is **read-only by default**. The only write action is clearing trouble codes, and it needs explicit confirmation.
- **Do not use the app while driving.** Have a passenger operate it, or use it while parked.
- Service intervals are typical defaults. Check your car's owner's manual and adjust them.

## Project structure

| Module | What it contains |
|---|---|
| `core/obd` | Pure Kotlin/JVM:<br>• ELM327 session (serialized commands, timeouts, resync)<br>• OBD-II PID and DTC decoding, freeze frame<br>• Iranian ECU catalog<br>• demo vehicle<br>• raw traffic log |
| `app` | Android app with Jetpack Compose and Material 3:<br>• connect, live-data, trouble-code and readiness screens; PDF report<br>• Bluetooth and Wi-Fi (TCP) transports<br>• garage: service plans, scheduler, history, backup (`garage/`)<br>• services and settings screens; colour palettes<br>• daily reminder worker and notification (`reminders/`)<br>• DataStore settings; log sharing through a FileProvider |
| `features/` | Research notes (in Persian): diagnostic features, vehicles, ECUs and protocols for Iranian cars, roadmap and sources |
| `config/detekt` | Static analysis configuration |

## Tech stack

- **Language and build:** Kotlin 2.5, Gradle Kotlin DSL with a version catalog, AGP 9.5.
- **UI:** Jetpack Compose (BOM) and Material 3.
- **Concurrency and storage:** Coroutines and Flow; DataStore for settings; kotlinx-serialization JSON for the garage; WorkManager for reminders.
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

| Permission | Why | When it is asked |
|---|---|---|
| `BLUETOOTH_CONNECT` (Android 12+), `BLUETOOTH` (Android 11 and older) | Connect to an already-paired adapter | When you connect over Bluetooth |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Open a TCP socket to a Wi-Fi adapter on its own network; nothing is sent anywhere else | Granted at install |
| `ACCESS_LOCAL_NETWORK` (Android 17+) | Reach the Wi-Fi adapter, which is a device on the local network | When you tap Connect on the Wi-Fi card |
| `POST_NOTIFICATIONS` (Android 13+) | Service reminders | Only when you turn reminders on, after a short explanation. If you decline, reminders still show inside Services and the app links to the system settings. |

The app does not scan for devices and does not need location.

## Contributing

- Keep commits small and focused.
- Every bug fix should come with a regression test.
- Protocol parsing should be table-tested.
- Project conventions are in [CLAUDE.md](CLAUDE.md).
- Real-car traffic logs are especially welcome: use **Share raw adapter log** in the app. They are the best way to confirm how each Iranian ECU behaves.

## License

[MIT](LICENSE)
