# PhonePanel — English UI Preview

PhonePanel is a lightweight Android companion interface for a Windows PC. This refresh introduces a premium dark theme, English-only labels, bottom navigation, and a custom launcher icon.

## Android compatibility
- Minimum Android version: 4.0.3 (API 15)
- Tested UI baseline: Huawei U8825D / Android 4.0.4
- Native Android Java views; no AndroidX, Compose, or third-party runtime libraries
- Compile SDK: 33
- Android Gradle Plugin: 7.4.2
- Gradle: 7.5.1
- GitHub Actions build JDK: 17

## Build
Push the project to the `main` branch or run **Build PhonePanel APK** manually from GitHub Actions. Download the `PhonePanel-debug-apk` artifact.

## Current scope
This is the redesigned Android UI foundation. It includes Home, Hardware, Shortcuts, and Controls pages, plus saved PC connection settings. Hardware values are intentionally shown as placeholders until the Windows companion/server is implemented. Shortcuts and remote controls are UI placeholders and do not yet execute PC actions.

## Important
The app currently does not connect to a Windows server or provide live hardware metrics. The next development phase is the Windows companion and the local-network API.
