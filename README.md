# PhonePanel (Android compatibility test)

This is a small Android test app intended to check whether the Huawei U8825D / Android 4.0.4 can install and run a basic PhonePanel interface.

## Build
GitHub Actions builds a debug APK automatically after files are pushed to the `main` branch. It can also be started manually from the Actions tab using **Build PhonePanel APK**.

The APK artifact is named `PhonePanel-debug-apk`.

## Compatibility
- minSdk: 15 (Android 4.0.3+)
- targetSdk: 19
- Java source compatibility: 8
- Android Gradle Plugin: 7.4.2
- Gradle: 7.5.1
- JDK: 11

## Important scope
This is a compatibility-test app, not the finished PC companion. It displays a basic Persian UI, saves connection settings locally, and tests basic controls. It does not yet connect to a Windows server or display live hardware metrics.
