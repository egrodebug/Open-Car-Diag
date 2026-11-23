---
name: obd-bluetooth-diagnostics
description: Use when working on vehicle communication in this car diagnostics app — Bluetooth Classic (SPP/RFCOMM) and BLE connections to ELM327-style OBD-II adapters, Android Bluetooth permissions, AT command initialization, OBD-II modes and PIDs, DTC reading/clearing, response parsing, reconnection, foreground services, and data logging. Trigger on anything touching Bluetooth, adapters, PIDs, DTCs, ECU, or live sensor data.
---

# OBD-II over Bluetooth on Android

## Architecture
```
VehicleRepository (Flow<LiveData>, readDtcs(), clearDtcs())
   └─ ObdSession        – command queue, timeouts, protocol state
        └─ ObdTransport  – interface: connect(), write(bytes), incoming: Flow<ByteArray>, close()
             ├─ ClassicSppTransport (RFCOMM, UUID 00001101-0000-1000-8000-00805F9B34FB)
             ├─ BleTransport        (GATT notify/write characteristics)
             └─ FakeTransport       (tests & demo mode, replays captured logs)
```
- Keep transport, protocol (ELM327/AT), and OBD semantics (modes/PIDs) in separate, pure-Kotlin-testable classes.
- All I/O on an injected IO dispatcher; one **serialized command queue** (ELM327 handles one command at a time) — use a `Mutex` or a `Channel` actor.
- Expose connection state as `StateFlow<ConnectionState>` (`Disconnected`, `Connecting`, `Initializing`, `Connected(protocol)`, `Error(reason)`).

## Permissions (API 31+)
- `BLUETOOTH_CONNECT` and `BLUETOOTH_SCAN` (with `android:usesPermissionFlags="neverForLocation"` if you don't derive location).
- API ≤ 30: `BLUETOOTH`, `BLUETOOTH_ADMIN`, and `ACCESS_FINE_LOCATION` for scanning (use `android:maxSdkVersion="30"`).
- Prefer **Companion Device Manager** for pairing/selection: better UX, fewer permissions, and allows background reconnection.
- Check `BluetoothAdapter.isEnabled`; prompt with `ACTION_REQUEST_ENABLE`. Handle denial gracefully.

## ELM327 init sequence (typical)
```
ATZ      reset (wait ~1 s)
ATE0     echo off
ATL0     linefeeds off
ATS0     spaces off (optional; parse both)
ATH0     headers off (ATH1 when you need ECU addresses)
ATSP0    auto protocol
0100     supported PIDs 01–20 (triggers protocol search)
```
- Responses end with the `>` prompt — read until `>` with a timeout; never assume one read = one response.
- Handle `SEARCHING...`, `NO DATA`, `UNABLE TO CONNECT`, `CAN ERROR`, `BUS INIT: ...ERROR`, `?`, `STOPPED`.
- Many cheap clones misreport versions/support; detect capabilities by trying commands, not by version string.

## OBD-II essentials
- Mode 01 live data (e.g. `010C` RPM = ((A*256)+B)/4, `010D` speed = A km/h, `0105` coolant = A−40 °C).
- Query supported PIDs (`0100`, `0120`, `0140`…) and only poll supported ones.
- Mode 03 stored DTCs, 07 pending, 0A permanent, 04 clear DTCs (destructive: resets readiness monitors — require explicit confirmation), 09 vehicle info (VIN `0902`).
- DTC decoding: first 2 bits → P/C/B/U, then digits. Multi-frame (ISO-TP) responses must be reassembled.
- Keep PID definitions as data (table of formula, unit, range), not scattered `when` branches.

## Reliability
- Timeouts per command; retries with backoff; auto-reconnect when link drops; surface state to UI.
- Poll rate adaptive to adapter speed; batch multiple PIDs per request where supported (CAN allows up to 6).
- Long-running logging → **foreground service** with `connectedDevice` type and a persistent notification; stop when disconnected.
- Close sockets/GATT in `finally`/`awaitClose`; one connection owner (singleton session).

## Safety & privacy
- Read-only by default. Writes/actuation tests/clear codes are gated behind explicit, informed confirmation.
- Show a "don't use while driving" notice.
- VIN and location are personal data: store locally, opt-in for export/share, never log in release.

## Testing
- Capture real adapter sessions to text fixtures and replay them through `FakeTransport`.
- Table-driven tests for every PID formula and DTC decoder, including malformed/partial responses.
