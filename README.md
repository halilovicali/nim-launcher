<p align="center">
  <img src="logo.png" alt="nim" width="320">
</p>

<h1 align="center">nim</h1>

`nim` is a private, text-only Android launcher built for a deliberately small home screen.

## First version

- A configurable list of app names with no icons.
- A clock. Long-press it to open settings.
- Optional weather for a manually entered city.
- Swipe up anywhere on the home screen to fuzzy-search all allowed apps.
- Press the keyboard action/Enter to launch the best search result.
- Separate per-app controls for appearing on Home and in Search.

## Privacy

nim has no analytics, advertising SDK, account, telemetry, or location permission. Settings and the last weather reading stay in Android's private app storage. Weather is off by default. If you enable it, nim sends the selected city to [Open-Meteo](https://open-meteo.com/). Weather refreshes start on Home at most about once every 30 minutes.

The launcher asks Android only for activities that advertise themselves as launchable. It does not request the broad `QUERY_ALL_PACKAGES` permission.

The optional notification-count setting requires Android Notification Access. nim uses it to count active notifications per app; notification content is neither displayed nor stored.

## Build and install

1. Open this directory in a current Android Studio installation with JDK 17 and Android SDK 37 installed.
2. Let Gradle sync, select your Pixel 8, and run the `app` configuration.
3. Approve Android's prompt to make nim the Home app. You can request it again from nim settings.
4. Long-press the clock, choose apps for Home, and optionally enable weather for a city.

The command-line equivalents are:

```sh
./gradlew test assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To return to Pixel Launcher, open Android Settings, search for **Default home app**, and select Pixel Launcher.
