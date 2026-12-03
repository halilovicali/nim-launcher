<p align="center">
  <img src="logo.png" alt="nim" width="320">
</p>

<h1 align="center">nim</h1>

`nim` is a private, text-first Android launcher built for a deliberately minimalistic Android experience.

## Features

### Minimal home screen

- A text-only Home app list with no app icons.
- Tap an app name to launch it.
- Choose exactly which apps are shown and drag them into any order.
- Rename apps -- for example, `WhatsApp` to `Messaging` or `Kindle` to `Reading` -- and reset them to their original names at any time.
- Optional active-notification counts beside app names, such as `WhatsApp (5)`.
- A list height capped at 70% of the available area, with a fade that indicates more apps can be scrolled.
- Automatic black or white Home text based on the wallpaper and selected dimming level.
- The list moves closer to the clock when weather is disabled instead of reserving an empty widget gap.
- System gesture space at the bottom is kept clear, and scrolling the app list does not trigger vertical launcher gestures.
- Briefly hold blank Home space to open the set switcher, or long-press the clock for Settings.

### Text and Home-list settings

- The **Text** section sits directly above **Home list**. It contains **Use monospace font**, **Spacing between letters**, **Font weight**, and **Text outline**.
- Monospace applies to the Home app list, clock, weather, and launcher search.
- Choose from six letter-spacing levels from Compact to Spacious, six font weights from Regular to Black, and seven outline levels from Off to Maximum. Thin is the default outline.
- **Home list** controls left or right alignment of app names and notification counts, whether to show those counts, spacing between apps, and the list's top offset.
- App spacing and top offset each have six levels. All Text and Home list settings are stored per set.

### Clock and weather

- Six clock positions: top left, top center, top right, bottom left, bottom center, and bottom right.
- Six clock-size levels.
- Large clock sizes automatically shrink only when necessary, keeping the time and AM/PM on one line.
- AM/PM or 24-hour time.
- Long-press the clock to open Settings.
- An optional weather widget for a manually selected city.
- Weather follows the clock's position and alignment and shows current conditions, temperature in Celsius, and the resolved city.
- Weather readings are cached and refreshed at most once every 30 minutes while Home is visible.
- If a refresh fails, the widget can display the last cached reading.

### Search

- Fast fuzzy search across installed launchable apps, including custom and original app names.
- Swipe up across almost the entire Home screen opens search by default, and the gesture can be reassigned.
- Press Enter or the keyboard action to launch the best match immediately.
- Tap a result to launch it.
- Tap blank space while the query is empty, use Back, or tap Close to dismiss search.
- When **Use monospace font** is enabled for the active set, the search placeholder, typed query, app results, and Close button use monospace.
- Search tools in both the Shown and Not shown app tables make moving a specific app quick.

### Gestures and actions

- Configurable swipe up, swipe down, swipe left, and swipe right gestures based on movement direction from anywhere on Home, including the side edges.
- Side gestures use nim's assigned action instead of Android's launcher-back animation while Home is active.
- The bottom system-navigation region is excluded, and vertical gestures do not fire while the app list is being scrolled.
- Each direction can launch an app or perform an action. Choose **Launch app** to search installed apps by name or **Perform action** to browse built-in actions.
- Available actions: Open search, Toggle flashlight, Volume controls, Internet controls, Set timer, Show alarms, and Open set switcher.
- Gestures can also be cleared completely.
- Swipe up defaults to Open search.

### Home sets

- Create any number of named sets for different contexts, such as Default, Work, or Driving.
- Every set has its own clock, weather and city, wallpaper and dimming, text settings, Home-list layout, notification-count setting, gestures, app names, shown apps, and app order.
- New sets begin as an independent copy of the currently selected profile.
- Add, rename, delete, and switch sets.
- Select a custom set in Settings to edit its profile; a compact `editing set / name` indicator makes the current scope clear. The indicator stays hidden for Default.
- Theme is the only global appearance setting; every other profile option can vary by set.
- Briefly hold blank space on Home to open the set cards.
- The switcher opens centered on the active card. Swipe through cards to preview each set's wallpaper and shown apps, or tap a card to activate it.
- Create and edit sets from compact header actions, or delete a custom set from its card after confirmation.
- Open the set switcher with a configurable gesture.
- Give each set a custom wallpaper or let it inherit the Default set wallpaper.
- A compact wallpaper menu on custom sets offers `Use default wallpaper` and `Choose custom wallpaper` without cluttering the card.

### Wallpapers

- Add wallpapers through nim's custom wallpaper picker.
- Drag to position a photo and pinch or use the zoom slider to crop it before applying it.
- Apply the same wallpaper to both the Home screen and lock screen.
- Keep up to 12 recently used wallpapers for quick switching.
- Browse recent wallpapers in a compact three-column grid and remove individual entries.
- Open recent wallpapers through the set switcher.
- Non-default sets can inherit the Default wallpaper or retain their own custom wallpaper.
- Dim the visible wallpaper from 0% to 50% in 10% increments.
- Wallpaper dimming is stored independently for each set.
- Crop and set previews account for Android's system wallpaper scaling, while the Settings preview uses a dedicated high-resolution image.

### App management

- Separate Shown and Not shown app tables for the active set.
- Drag to reorder apps in Shown; hidden apps remain alphabetized and do not show drag controls.
- Move apps between the tables with clear visibility controls.
- Search either table to find and move an app directly.
- Display friendly application labels rather than package names.
- Renamed apps have an edit marker, and the rename screen preserves the original name for reference.
- App visibility, order, and custom names are independent for each set.

### Appearance and settings

- System, Light, and Dark theme modes shared globally across all sets.
- Complete light- and dark-compatible settings, search, dialogs, and pickers.
- A minimal settings design with monospace section headings and a condensed sans-serif interface font.
- An eye control toggles a fixed, non-interactive live Home preview above the scrollable settings.
- The preview updates while you edit the active set. It shows the wallpaper and dimming, clock position, size and format, weather, app list, notification counts, and text and list settings at a reduced scale.
- Settings for theme, sets, clock, weather, wallpaper, text, Home list, gestures, and apps.
- A shortcut to request the Android Home role when nim is not the default launcher.

## Privacy

nim has no analytics, advertising SDK, account, telemetry, or location permission. Settings and the last weather reading stay in Android's private app storage. Weather is off by default. If you enable it, nim sends the selected city to [Open-Meteo](https://open-meteo.com/). Weather refreshes start on Home at most about once every 30 minutes.

The launcher asks Android only for activities that advertise themselves as launchable. It does not request the broad `QUERY_ALL_PACKAGES` permission.

The optional notification-count setting requires Android Notification Access. nim uses it to count active notifications per app; notification content is neither displayed nor stored.

## Build and install

1. Open this directory in a current Android Studio installation with JDK 17 and Android SDK 37.1 or newer installed.
2. Let Gradle sync, select a device or emulator running Android 10 (API 29) or later, and run the `app` configuration.
3. Approve Android's prompt to make nim the Home app. You can request it again from nim Settings.
4. Long-press the clock, choose apps for Home, and optionally enable weather for a city.

The command-line equivalents are:

```sh
./gradlew test assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To return to your previous launcher, open Android Settings, search for **Default home app**, and select it there.
