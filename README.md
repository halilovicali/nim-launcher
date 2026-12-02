<p align="center">
  <img src="logo.png" alt="nim" width="320">
</p>

<h1 align="center">nim</h1>

`nim` is a private, text-first Android launcher built for a deliberately minimalistic Android experience. It keeps the home screen calm while offering extensive customization when you want it.

## Features

### Minimal home screen

- A text-only home app list with no app icons.
- Tap an app name to launch it.
- Choose exactly which apps are shown and drag them into any order.
- Rename apps -- for example, `WhatsApp` to `Messaging` or `Kindle` to `Reading` -- and reset them to their original names at any time.
- Optional active-notification counts beside app names, such as `WhatsApp (5)`.
- A list height capped at 70% of the available area, with a fade that indicates more apps can be scrolled.
- Automatic black or white home text based on the wallpaper and selected dimming level.
- System gesture space at the bottom is kept clear, and scrolling the app list does not trigger vertical launcher gestures.

### Home-list customization

- Regular or monospace typography across the app list, clock, and weather.
- Six font-weight levels from Regular to Black.
- Seven text-outline levels from Off to Maximum.
- Left- or right-aligned app names and notification counts.
- Six app-spacing levels from Compact to Spacious.
- Six top-offset levels from No offset to Large.

### Clock and weather

- Six clock positions: top left, top center, top right, bottom left, bottom center, and bottom right.
- Six clock-size levels.
- AM/PM or 24-hour time.
- Long-press the clock to open settings.
- An optional weather widget for a manually selected city.
- Weather follows the clock's position and alignment.
- Weather readings are cached and refreshed at most once every 30 minutes while Home is visible.

### Search

- Fast fuzzy search across installed launchable apps, including custom and original app names.
- Swipe up opens search by default, and the gesture can be reassigned.
- Press Enter or the keyboard action to launch the best match immediately.
- Tap a result to launch it.
- Tap blank space while the query is empty, use Back, or tap Close to dismiss search.
- Search tools in both the Shown and Not shown app tables make moving a specific app quick.

### Gestures and actions

- Configurable swipe up, swipe down, swipe left, and swipe right gestures across the home screen, including the side edges.
- Each direction can launch any app or perform an action.
- Available actions: Open search, Toggle flashlight, Volume controls, Internet controls, Set timer, Show alarms, Open set switcher, Next set, and Previous set.
- Gestures can also be cleared completely.
- Swipe up defaults to Open search.

### Home sets

- Create any number of named sets for different contexts, such as Default, Work, or Driving.
- Every set has its own clock, weather and city, wallpaper and dimming, home-list appearance, notification visibility, gestures, app names, shown apps, and app order.
- New sets begin as an independent copy of the Default profile.
- Add, rename, delete, and switch sets.
- Select a set in Settings to edit its profile; the “editing set / …” label identifies which set the settings apply to. Theme remains shared across all sets.
- Long-press blank space on Home to open a visual card-based set switcher.
- Swipe through set previews and tap a card to activate it.
- Open the switcher, move to the next set, or move to the previous set with configurable gestures.
- Give each set a custom wallpaper or let it inherit the Default set wallpaper.
- Choose wallpapers, edit sets, or create a new set directly from the set switcher.

### Wallpapers

- Add wallpapers through nim's custom wallpaper picker.
- Move, scale, and crop a photo before applying it.
- Apply the same wallpaper to both the home screen and lock screen.
- Keep up to 12 recently used wallpapers for quick switching.
- Browse recent wallpapers in a compact three-column grid and remove individual entries.
- Open recent wallpapers by long-pressing an app name or through the set switcher.
- Separate Default and Custom wallpaper sources for non-default sets.
- Dim the visible wallpaper from 0% to 50% in 10% increments.
- Wallpaper previews account for Android's system wallpaper scaling.

### App management

- Separate Shown and Not shown app tables for the active set.
- Drag to reorder apps in Shown; hidden apps remain alphabetized and do not show drag controls.
- Move apps between the tables with clear visibility controls.
- Search either table to find and move an app directly.
- Display friendly application labels rather than package names.
- Renamed apps have an edit marker, and the rename screen preserves the original name for reference.

### Appearance and settings

- System, Light, and Dark theme modes shared globally across all sets.
- Complete light- and dark-compatible settings, search, dialogs, and pickers.
- A minimal settings design with monospace section headings and a condensed sans-serif interface font.
- Settings for theme, clock, weather, wallpaper, home list, gestures, sets, and apps.
- A shortcut to request the Android Home role when nim is not the default launcher.

## Privacy

nim has no analytics, advertising SDK, account, telemetry, or location permission. Settings and the last weather reading stay in Android's private app storage. Weather is off by default. If you enable it, nim sends the selected city to [Open-Meteo](https://open-meteo.com/). Weather refreshes start on Home at most about once every 30 minutes.

The launcher asks Android only for activities that advertise themselves as launchable. It does not request the broad `QUERY_ALL_PACKAGES` permission.

The optional notification-count setting requires Android Notification Access. nim uses it to count active notifications per app; notification content is neither displayed nor stored.

## Build and install

1. Open this directory in a current Android Studio installation with JDK 17 and Android SDK 37.1 or newer installed.
2. Let Gradle sync, select an Android device or emulator, and run the `app` configuration.
3. Approve Android's prompt to make nim the Home app. You can request it again from nim settings.
4. Long-press the clock, choose apps for Home, and optionally enable weather for a city.

The command-line equivalents are:

```sh
./gradlew test assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To return to your previous launcher, open Android Settings, search for **Default home app**, and select it there.
