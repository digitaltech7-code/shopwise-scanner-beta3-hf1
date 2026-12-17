# Cloud APK build quick guide

Recommended route: GitHub Actions (included workflow). Alternative: Bitrise.

The workflow is configured to build `assembleDebug` and upload the APK as an Actions artifact. It does not require Android Studio or a local Android SDK.

GitHub docs: https://docs.github.com/en/actions
Bitrise Android guide: https://docs.bitrise.io/en/bitrise-ci/getting-started/quick-start-guides/getting-started-with-android-projects

Do not use an online website that asks for your ERP staff password, database credentials, or signing keystore. Only upload the project source to a trusted private repository/build account.
