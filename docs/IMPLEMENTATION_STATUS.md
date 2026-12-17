# SHOPWISE Scanner Beta 3 — implementation and release status

Target device: Zebra TC21 / Android 11 / DataWedge 11.3.28  
Application ID: `ng.shopwise.scanner`  
Display name: `Shopwise`  
Version: `1.0.0-beta3`

## Confirmed client capabilities in this source
- Perfex staff authentication through the existing SHOPWISE Scanner API (`POST /session`).
- Bearer-token product lookup (`GET /item/{barcode_or_item_code}`).
- Product details and assigned-warehouse balances from the API response.
- Logout (`POST /logout`).
- Zebra DataWedge intent receiver for `ng.shopwise.scanner.SCAN` and `com.symbol.datawedge.data`.
- App display name and launcher icons using the user-approved SHOPWISE logo.
- Scroll container is now correctly installed as the Activity content view. The previous code constructed a ScrollView but displayed only its child LinearLayout.

## First-release scope approved by user
1. Inventory Lookup.
2. Price Management.
3. Stock Count.
4. Receiving Vouchers.

## Important API dependency / incomplete functionality
The currently installed server API 0.3.1 supports session, me, logout, item lookup and authorised selling-price update. The Android Beta 2 source did not implement the price-update screen. The server API does not yet expose the complete stock-count session/submission and Receiving Voucher selection/line-quantity/posting workflows required for the approved scope.

Therefore this Beta 3 source is a corrected, branded client foundation, not yet a complete operational implementation of all four workflows. Do not represent stock count or receiving as live until their server endpoints and audit-safe posting paths are implemented and tested. Do not directly update Inventory stock tables from the Android client.

## Known diagnostic limitation
The user's Beta 2 app crashes on launch on the TC21. No Android logcat crash report has yet been supplied. The source review identified and corrected a ScrollView/content-view wiring defect, but that defect alone is not proven to be the cause of the startup crash. A successful cloud compilation does not prove runtime stability. Capture `adb logcat` from the physical TC21 before treating the crash as conclusively fixed.

## Build output
GitHub Actions produces `Shopwise.apk` in the `Shopwise-Android-APK` artifact. Package ID remains `ng.shopwise.scanner` so Android can treat it as an update when signing keys match. This is a debug build for controlled testing, not a production-signed release.
