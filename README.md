# NEXORA Launcher

NEXORA is a native Android home-screen launcher built with Kotlin and Jetpack Compose.

## Current implementation

- Registers as an Android Home app so the user can choose it as the default launcher.
- Reads launcher activities visible through Android package visibility.
- Shows only apps marked by Android as system or updated-system apps.
- Uses the installed app's real label and icon.
- Opens the selected installed app through Android's launch intent.
- Displays the device's current time and date.

Downloaded apps are not uninstalled, disabled, or modified. They are simply excluded from the current NEXORA home screen.

## Build

The GitHub Actions workflow builds a debug APK on pushes to `main` and pull requests targeting `main`.

Workflow: `.github/workflows/android.yml`

Build command:

```bash
gradle assembleDebug
```

The debug APK is produced at:

```
app/build/outputs/apk/debug/app-debug.apk
```

## Package

- Application ID: `com.nexora.launcher`
- Minimum Android version: Android 6.0 (API 23)
- Target SDK: 35
- Version: 0.1.0

## Important Android limitations

NEXORA is a launcher application running on top of Android, not a replacement Android operating system. Access to system bars, notification controls, protected settings, and other privileged functions is governed by Android and device-manufacturer permissions.
