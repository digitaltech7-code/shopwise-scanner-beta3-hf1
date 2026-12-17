# SHOPWISE Scanner Beta 3

- Changed Android display name to Shopwise.
- Added approved SHOPWISE launcher artwork at Android density sizes and round-icon variants.
- Kept application ID `ng.shopwise.scanner` for upgrade continuity.
- Advanced version to 1.0.0-beta3 / versionCode 3.
- Fixed ScrollView attachment: page creation now retains the ScrollView and the Activity displays it, rather than displaying only its child layout.
- Changed GitHub Actions artifact name to `Shopwise-Android-APK` and APK filename to `Shopwise.apk`.
- Documented reference APK findings and first-release feature/API gaps.

Not claimed as completed: runtime crash resolution, full price editing UI, stock-count submission, Receiving Voucher submission. The physical TC21 crash needs a logcat report and device retest; stock count and receiving require audit-safe server endpoints before implementation can be considered complete.
