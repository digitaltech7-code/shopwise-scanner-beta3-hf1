# SHOPWISE Scanner — Android Beta 3 source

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

## What this Beta 3 source contains
- Existing Perfex staff sign-in using `POST /session`.
- Bearer-token product lookup using `GET /item/{barcode_or_item_code}`.
- Assigned warehouse stock display.
- Logout using `POST /logout`.
- Zebra DataWedge intent receiver.
- Corrected ScrollView attachment to the Activity content view.
- Approved SHOPWISE logo as Android launcher icon.
- Android application display name `Shopwise`.
- GitHub Actions build that names the output `Shopwise.apk`.

## Important feature status
This is not yet the complete four-workflow release. The currently installed Scanner API 0.3.1 supports authentication, item lookup, logout and authorised selling-price update. The mobile client still needs the price-edit screen. Stock Count and Receiving Voucher need additional server-side endpoints that use the existing Inventory posting/audit workflows. Those operations must not be simulated by direct stock-table updates.

The previous Beta 2 crash has not been conclusively diagnosed because a device logcat report has not yet been provided. This source corrects a discovered UI container wiring defect, but only a successful run on the Zebra TC21 can confirm startup stability.

## Build with GitHub Actions (no Android Studio required)
1. Extract this ZIP.
2. Upload the extracted project contents, including the hidden `.github` folder, to the root of the private GitHub repository `digitaltech7-code/shopwise-inventory-scanner`.
3. Allow GitHub to update the existing files.
4. Open **Actions** and run **Build SHOPWISE Scanner APK**.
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
