# SHOPWISE Scanner — Consolidated Android source

**Display name:** Shopwise  
**Application ID:** `ng.shopwise.scanner`  
**Target hardware:** Zebra TC21, Android 11, DataWedge 11.3.28  
**Perfex API:** `https://erp.shopwise.ng/shopwise_scanner/scanner_api`

## Approved first-release scope
- Inventory Lookup
- Price Management
- Stock Count
- Receiving Vouchers

The uploaded HHT reference APK is a Flutter warehouse application. Its visible workflow concepts, scan feedback and separated warehouse tasks are useful design references. Its proprietary compiled Flutter implementation and its Business Central/Alletec service integrations are not copied into this Java client. SHOPWISE retains its own Perfex Scanner API authentication and data model.

## Consolidated functionality
- Existing Shopwise staff authentication through the Scanner API.
- Inventory Lookup with scan-batch queue and explicit ERP submission.
- Price Management with required reason and permission-checked update.
- Stock Count capture and submission to Inventory's existing stock-take records; no stock balance mutation.
- Receiving Vouchers from approved Store Orders, with authoritative outstanding line selection and Inventory model validation.
- No audit-trail screen in Android; activity history is displayed inside the ERP web lookup.
- Zebra DataWedge intent receiver and SHOPWISE launcher branding.

The companion API module is required for the new batch, warehouse, stock-count and receiving endpoints. Install the companion server package before using these workflows.

## Build with GitHub Actions (no Android Studio required)
1. Extract this ZIP.
2. Upload the extracted project contents, including the hidden `.github` folder, to the root of the private GitHub repository `digitaltech7-code/shopwise-inventory-scanner`.
3. Allow GitHub to update the existing files.
4. Open **Actions** and run **Build SHOPWISE Scanner Consolidated Beta 4**.
5. After success, download artifact **Shopwise-Android-APK**.
6. Extract it; the APK is named **Shopwise.apk**.
7. Install on the TC21. The package ID remains `ng.shopwise.scanner` to support in-place updates when the signing certificate matches the installed build.

Build environment: Java 17, Gradle 8.7, Android SDK 35, build-tools 35.0.0. The workflow creates a debug APK for internal testing. It is not a production release signature.

## DataWedge profile
Configure a DataWedge profile for the Shopwise app and send scanner output as an Intent:
- Intent action: `ng.shopwise.scanner.SCAN`
- Intent category: `android.intent.category.DEFAULT`
- Intent delivery: Broadcast or Start Activity, according to the device profile setup.
- Extra key: `com.symbol.datawedge.data_string`

The app also accepts the common `com.symbol.datawedge.data` action.


## Beta 3 HF2
- Removed the word Perfex from the staff sign-in instruction.
- Improved API response handling: non-JSON responses now display HTTP status, content type and a short sanitized response preview instead of a generic JSONObject conversion exception.
- Android version: 1.0.0-beta3-hf2 (versionCode 4).

## Consolidated release notes
- Version `1.0.0-beta4-consolidated` (versionCode 5).
- Four approved workflows are implemented in the Android client.
- Scanned lookup items are queued locally and explicitly submitted to the ERP.
- No audit trail is presented in the mobile app; review activity under Scanner Activity History in the ERP web lookup.
