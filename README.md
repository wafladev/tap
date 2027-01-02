<p align="center">
  <img src="docs/logo.png" alt="Tap logo" width="420">
</p>

# Tap

Tap is a small Android utility that puts your favourite apps one swipe away. Pick an app inside Tap, add its tile to the Quick Settings shade, and launch it with a single tap without returning to the home screen or searching the app drawer.

Tap is built with Kotlin and Jetpack Compose using Material 3. On Android 12 and newer the interface follows the system dynamic colour palette (Material You), and in dark mode it uses the dark colour scheme. The app contains no ads, no analytics, no network access and requests no permissions. The interface is available in English and Russian and follows the system language by default.

<p align="center">
  <img src="docs/screenshot-apps.png" alt="Tap app screen with configured slots" width="45%">
  &nbsp;&nbsp;
  <img src="docs/screenshot-tiles.png" alt="Tap tiles in Quick Settings" width="45%">
</p>

## Android compatibility

Tap runs on **Android 8.0 Oreo (API 26) and newer**. The minimum SDK is 26, the target SDK is 37 and the project is compiled against Android SDK 37.1.

| Android version | API level | What to expect |
| --- | --- | --- |
| Android 8.0 Oreo | 26 | Minimum supported version. Tiles are added manually from the Quick Settings edit screen. |
| Android 8.1 - 11 | 27 - 30 | Same manual tile flow as Android 8.0. |
| Android 12 - 12L | 31 - 32 | Material You dynamic colours in the app; tiles are still added manually. |
| Android 13 | 33 | Tap can show the system "Add tile" prompt. Themed app icons use the monochrome layer. |
| Android 14 - 16 | 34 - 37 | System "Add tile" prompt and the modern `PendingIntent` path for launching apps from tiles. |

The current build was tested on a Nothing Phone running Android 16, including the system add-tile prompt and monochrome tile icons in the Quick Settings shade. Behaviour of the add-tile prompt may vary on heavily customised vendor ROMs; in that case, add a tile manually as described below.

## Languages

Tap ships with two complete string sets: English in `res/values/strings.xml` (the default fallback) and Russian in `res/values-ru/strings.xml`. The active language is chosen from the system locale, so a device set to Russian shows Russian and a device set to any other language falls back to English.

Android 13 and newer also expose the app language in system settings because the manifest declares `android:localeConfig="@xml/locales_config"` with the supported locales `en` and `ru`. Users can keep Tap on the system language or pick English or Russian for the app independently. Tile labels, toast messages, dialogs, snackbars and the app picker all use the same string resources.

## Features

- Choose any installed app with a launcher activity. The picker supports search by app name or package name and shows each app's icon.
- Up to 8 tiles at the same time. New apps fill the first free slot.
- Replace or remove an app from its slot. Removal can be undone from the snackbar.
- Each tile shows the selected app's name and a monochrome version of its icon.
- Tap opens the selected app directly from the Quick Settings shade.
- If an app is uninstalled, its slot falls back to an empty placeholder tile.
- The "Add to shade" button asks Android 13+ to add the tile through the official system prompt. On older versions, or if the prompt cannot be shown, Tap displays step-by-step manual instructions.
- All data stays on the device in `SharedPreferences`.

## How it works

### Static tile slots

Android requires every Quick Settings tile (`TileService`) to be declared statically in the application manifest. An app cannot create an arbitrary number of new tiles at runtime for other apps.

Tap solves this with eight pre-declared tile services, `TileSlot1` through `TileSlot8`. Each slot stores the component name, package name and display label of one selected app. Choosing an app only changes the icon, label and launch target of an existing slot. Empty slots are shown as "Launch 1" through "Launch 8" in English or "Запуск 1" through "Запуск 8" in Russian, and open Tap when tapped so the user can configure them.

### App selection

The picker queries launcher activities through `PackageManager` (`ACTION_MAIN` with `CATEGORY_LAUNCHER`). The manifest includes the matching `<queries>` element, which is required on Android 11+ to see other launchable apps. The list is sorted with a locale-aware collator and filtered to include one entry per package. Tap excludes itself from the list.

### Icon handling

- The app picker uses full-colour app icons.
- Quick Settings tiles need a monochrome icon. Tap reads the app's icon, takes the `monochrome` layer on Android 13+ when available, or falls back to the foreground layer of an adaptive icon. For legacy icons it uses the icon itself.
- The chosen layer is rendered, converted to a white silhouette with alpha preserved, cropped to its visible content and scaled so the glyph fills the tile consistently.
- The slot preview inside Tap uses the same monochrome silhouette as the shade.

### Adding a tile

On Android 13+, `StatusBarManager.requestAddTileService` opens the system dialog that asks the user to add the tile with the selected app's icon and label. The result is reported in a snackbar; if the dialog is dismissed or the request fails, Tap shows the manual dialog.

On Android 8 - 12, Tap shows the manual dialog directly: open the Quick Settings shade, tap Edit, find the tile named "Launch N" (or "Запуск N" in Russian), and drag it into the active tiles. After it is added, the tile switches to the selected app's name and icon.

### Launching an app

When a tile is tapped, Tap resolves the stored component and builds a launcher intent. If the original activity no longer exists, it falls back to the package's launch intent. On Android 14+ the intent is wrapped in a `PendingIntent` and passed to `startActivityAndCollapse(PendingIntent)`; older versions use the legacy `startActivityAndCollapse(Intent)` method.

### Storage

Slot assignments are stored in `SharedPreferences` under the name `tap_slots`. Each slot uses three keys for the package name, activity name and cached label. On first access Tap copies any existing assignments from the legacy `quick_launch_slots` file and clears it, so updating from the earlier internal naming keeps configured slots. After every change Tap refreshes the affected tile through `TileService.requestListeningState`.

## How to use

1. Open Tap and tap **Add app**.
2. Choose an app from the list. The first free tile slot is assigned automatically.
3. On Android 13+, confirm the system dialog to add the tile to Quick Settings. If the dialog was dismissed, tap **Add to shade** on the app card again.
4. On Android 8 - 12, or when adding manually: open the Quick Settings shade, tap Edit, find the tile named "Launch N" (or "Запуск N" in Russian) and drag it into the active tiles.
5. Tap the tile in the shade to launch the app.

To change the app in a slot, tap **Replace**. To free a slot, tap the remove button; the snackbar offers **Undo**.

## Installation

Prebuilt APKs are attached to the Releases page of this repository.

Download the latest `Tap-0.2.apk` and install it on the device, or use ADB:

```powershell
adb install -r Tap-0.2.apk
```

Starting with 0.2, release APKs are signed with the project's private release key, which is configured as described under Release signing. The earlier 0.1 APK was signed with the Android debug key, so installing 0.2 over 0.1 requires uninstalling the old copy first. In general, builds signed with different keys cannot replace each other.

The application ID is `dev.wafla.tap`. It is separate from the earlier `dev.wafla.quicklaunch` package, so both can be installed side by side.

## Build from source

Requirements:

- JDK 17 or newer (Android Studio's bundled JBR works).
- Android SDK with platform 37.1 installed.
- Gradle is provided through the wrapper; no separate Gradle installation is needed.

From the project root:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat assembleDebug --offline
```

The resulting APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Run lint with:

```powershell
.\gradlew.bat lintDebug --offline
```

The build uses Gradle 9.6.0 and Android Gradle Plugin 9.5.3.

### Release signing

Release builds read signing credentials from `keystore.properties` in the project root. The file and the `keystore/` directory are ignored by Git and must never be committed. `keystore.properties.example` shows the expected format:

```properties
storeFile=keystore/tap-release.jks
storePassword=change-me
keyAlias=tap
keyPassword=change-me
```

To create a new release key with the JDK tools:

```powershell
New-Item -ItemType Directory -Force keystore
& 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe' -genkeypair -v `
  -keystore keystore/tap-release.jks -alias tap -keyalg RSA -keysize 4096 `
  -validity 10000 -storetype PKCS12
```

Then copy `keystore.properties.example` to `keystore.properties`, fill in the passwords and the relative keystore path. Back up both files: losing the release key means future builds cannot update existing installations.

Build the signed release APK:

```powershell
.\gradlew.bat assembleRelease --offline
```

The signed APK is written to `app/build/outputs/apk/release/app-release.apk`. If `keystore.properties` is absent, the release variant is built unsigned and the debug build still works without any signing secrets.

## Project structure

```text
app/
  build.gradle.kts                     Application module configuration
  src/main/
    AndroidManifest.xml                Manifest, launcher activity, 8 tile services, <queries>
    kotlin/dev/wafla/tap/
      MainActivity.kt                  Compose entry point
      data/
        AppIcons.kt                    Full-colour icons and monochrome tile silhouettes
        InstalledApps.kt               Loads launchable apps via PackageManager
        SlotModels.kt                  Slot data classes and constants
        SlotStore.kt                   SharedPreferences persistence
      tiles/
        SlotTileService.kt             Base TileService and TileSlot1..TileSlot8
        TileSlots.kt                   Slot-to-service mapping, refresh, system add prompt
      ui/
        AppPickerScreen.kt             Searchable app picker
        HomeScreen.kt                  Slot cards, empty state, manual dialog
        TapApp.kt                      Application state and navigation
        TapTheme.kt                    Material 3 theme with dynamic colours
    res/
      drawable/                        Vector icons, including the adaptive icon layers
      mipmap-anydpi-v26/               Adaptive launcher icon
      mipmap-anydpi-v33/               Adaptive launcher icon with monochrome layer
      values/                          English strings (default), colours, theme
      values-night/                    Dark theme
      values-ru/                       Russian strings
      xml/locales_config.xml           Supported locales for Android 13+ app language
artwork/
  tap-logo.svg                         Source logo
docs/
  logo.png                             Logo used in this README
  screenshot-apps.png                  Screenshot of the app slots screen
  screenshot-tiles.png                 Screenshot of the tiles in Quick Settings
keystore.properties.example            Template for local release signing credentials
LICENSE                                MIT license
```

## Technical details

- Language: Kotlin 2.4.21.
- UI: Jetpack Compose with Material 3 (Compose BOM 2026.12.00), `androidx.activity:activity-compose` 1.13.1, `androidx.core:core-ktx` 1.19.1.
- SDK levels: `minSdk 26`, `targetSdk 37`, `compileSdk 37` with minor API level 1.
- Version: `versionName "0.2"`, `versionCode 3`.
- Package and namespace: `dev.wafla.tap`.
- Permissions: none. Tap does not request internet access.
- Storage: local `SharedPreferences` only (`tap_slots`, with one-time migration from `quick_launch_slots`).
- Languages: English (default) and Russian, selected from the system locale; per-app language selection on Android 13+ through `res/xml/locales_config.xml`.
- Launcher icon: adaptive icon based on `artwork/tap-logo.svg`, with a black background, a dark rounded plaque containing the figure and the "tap" wordmark, and a separate monochrome layer for themed icons on Android 13+. Empty tile placeholders use the figure silhouette from the same logo.
- Release signing: optional local signing config read from `keystore.properties`; credentials and keystore files are excluded from version control.

## Known limitations

- Only 8 tiles can exist because Android requires every `TileService` to be declared in the manifest.
- One app is listed once in the picker, even if it has several launcher activities.
- The system add-tile prompt is available only on Android 13+. Older versions use manual placement.
- Some vendor ROMs customise the Quick Settings edit screen or the add-tile dialog, so the exact steps and labels may differ.

## License

Tap is released under the MIT License. See [LICENSE](LICENSE) for the full text.
