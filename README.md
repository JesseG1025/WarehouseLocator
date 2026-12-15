# Warehouse Location Scanner

> Modernized, native Android application designed for high-speed warehouse floor operations. Features a dual-server architecture and encrypted token authentication to securely interface with legacy systems via a streamlined, error-proof scanning experience.

## Hardware Integration

This application is optimized and designed specifically for the **Zebra TC22** enterprise handheld scanner. Bypasses standard camera-based scanning by directly utilizing the Zebra **DataWedge** intent broadcast service for zero-latency barcode processing.

## Tech Stack

* **Language:** Kotlin
* **Minimum SDK:** Android 8.0 (API 26)
* **Target / Compile SDK:** API 37
* **Networking:** Retrofit2 & OkHttp3 (RESTful communication, Interceptors)
* **Security:** AndroidX Security Crypto (`EncryptedSharedPreferences`)
* **UI/UX:** Material Design (Dark Industrial Theme, Bottom Navigation Tabs)
* **Architecture:** MVVM (`MainActivity`, `ScanFragment`, `ItemLookupFragment`, `DiagnosticFragment`, `ScannerViewModel`, `ItemLookupViewModel`)

## System Architecture: Dual-Server Flow

The application bridges modern mobile security with legacy database infrastructure by routing traffic between two distinct internal endpoints:

1. **Authentication Server:** A Flask-based REST API that validates user credentials against a hashed SQLite database and issues a secure `X-API-Key` session token upon successful login.
2. **Operations Gateway:** A Windows Hyper-V server running legacy PyODBC drivers that receives the injected token, validates the session, and executes `UPDATE` commands on the Advantage Database Server (ADS).

## Key Features (Version 1.3.0)

* **Multi-Tab Bottom Navigation Architecture:** `MainActivity` hosts three persistent tabs (`Scan`, `Lookup`, and admin-only `Diagnostics`) and routes hardware scans exclusively to the currently visible tab via `ScanConsumer`.
* **Item Lookup Tab (`ItemLookupFragment` / `ItemLookupViewModel`):** Scan any item or case barcode to query `/api/wms/item_lookup/{item_code}` and inspect live inventory details without interfering with the put-away flow.
* **Admin Diagnostics Tab (`DiagnosticFragment`):** Role-gated inspector for administrators showing raw barcode payloads, hex byte breakdowns, GS1-128 GTIN extraction previews, live Wi-Fi SSID/RSSI signal quality, and Advantage Database Server (ADS) ping latency (`/api/wms/ping`).
* **GS1-128 & Case UPC Normalization (`BarcodeParser`):** Automatically strips AIM Code ID prefixes (e.g., `]C1`) and non-printable FNC1/Group Separator control bytes (`0x1D`), and extracts 14-digit GTIN-14 case codes before sending requests.
* **Secure Authentication & Resilient Role Resolution:** Full server-side login flow storing tokens and roles in `EncryptedSharedPreferences` (AES256_GCM), supporting nested `user.role`, top-level `role`/`roles`/`is_admin`, and JWT payload claims.
* **Automated Request Authorization (`AuthInterceptor`):** Automatically injects the stored `X-API-Key` into all operational HTTP headers. Rejects `401 Unauthorized` responses and instantly routes the user back to the login gate.
* **Actionable Error Messaging (`ErrorMessageHelper`):** Surfaces backend JSON error messages and human-readable network/HTTP error descriptions across login and scanning flows.
* **Zero-Latency Zebra DataWedge Integration (`ZebraScanReceiver`):** Listens for broadcast intent `com.frontera.scanner.ACTION` and supports both direct extra delivery (`com.symbol.datawedge.data_string`) and Android 11+ `contentResolver` URI decoding (`com.symbol.datawedge.decode_data`).
* **Two-Step Scan State Machine:** Strict enforcement of scanning sequence (1st scan: Source/Item, 2nd scan: Destination/Location) to prevent unintended data entry errors.

---

## Zebra DataWedge Configuration

Configure a DataWedge profile on the Zebra TC22 with the following settings:
* **Profile enabled:** Checked
* **Associated apps:** `com.example.warehouselocationscanner` (Activity: `*` or `.ui.scanner.MainActivity`)
* **Barcode input:** Enabled (enable required warehouse symbologies such as Code 128, GS1-128, UPC/EAN, and ITF-14)
* **Keystroke output:** Disabled
* **Intent output:** Enabled
  * **Intent action:** `com.frontera.scanner.ACTION`
  * **Intent category:** *(leave blank)*
  * **Intent delivery:** `Broadcast intent`

---

## Installation & Setup

To clone and compile this project locally, add your internal server IPs to `local.properties` (excluded from version control):
```properties
SERVER_IP=192.168.1.X    # Operations / WMS gateway (/scanner/location_update, /api/wms/*)
SERVER_IP2=192.168.1.Y   # Authentication server (/api/login)
```
These are injected at build time as `BuildConfig.SERVER_IP` and `BuildConfig.AUTH_SERVER_IP`.

### Build Commands
* **Compile Debug APK:** `./gradlew assembleDebug`
* **Run Unit Tests:** `./gradlew testDebugUnitTest`

---

## Roadmap

### Version 1.3.0 (Completed)
- [x] **Item Lookup Tab:** Added dedicated bottom-nav tab for real-time `/api/wms/item_lookup` queries.
- [x] **Admin Diagnostics Tab:** Added role-gated barcode payload/hex inspector, Wi-Fi RSSI monitor, and ADS database ping tool.
- [x] **GS1-128 / Case UPC Parsing:** Added `BarcodeParser` to strip AIM prefixes (`]C1`) and `0x1D` control bytes and extract 14-digit GTINs.
- [x] **Resilient Admin Role Resolution:** Added multi-format role parsing (nested `user`, top-level `role`/`roles`/`is_admin`, and JWT payload fallback).
- [x] **Friendly Error Messaging:** Added `ErrorMessageHelper` to surface actionable server and network errors across Login and Scan flows.

### Version 1.2.0 (Completed)
- [x] **API Migration:** Replaced raw HTTP connections with a Retrofit2 networking client.
- [x] **Secure Auth Flow:** Implemented username/password login endpoint routing.
- [x] **Token Persistence:** Upgraded storage to `EncryptedSharedPreferences` to prevent device-level token extraction.
- [x] **Network Security Overrides:** Patched Android 9+ cleartext traffic restrictions conflicting with DataWedge SDKs.

### Version 1.1.0 (Completed)
- [x] **Custom Adaptive App Icon:** Modern adaptive launcher icons for Android devices.
- [x] **Audio & Haptic Scan Feedback:** Audio tones (`ToneGenerator`) and vibration cues (`Vibrator`) for scan confirmation and error alerts.
- [x] **Recent Scans Session History:** On-screen log/list of recently completed item-location pairings during the active session.

### Version 1.0.0 (Completed)
- [x] **State Management:** Implement `ScannerViewModel` and `ScannerUiState`.
- [x] **UI Overhaul:** Dark Industrial, card-based Material Design interface.
- [x] **Hardware Scan Receiver:** Native `ZebraScanReceiver` DataWedge intent processing.
- [x] **Audit Logging:** Attach `device_id` and `user_id` signatures to HTTP POST requests to track all scan actions on the Hyper-V server.
