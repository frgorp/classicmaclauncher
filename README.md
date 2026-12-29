# Sky Atelier Launcher

A clean, rock-solid Android home launcher blending **Classic Macintosh** geometry (hairline menu bar, crisp `1.5dp` warm-ink borders, offset shadows, pinstriped WindowShade frames, desktop folders) with **Studio Ghibli** frosted rice-paper warmth and seamless **modern Android** adaptive icons.

## Screenshots

| Home & Bottom App Tray | Bottom Find App Drawer | Framed Widgets & Classic Folder | Ghibli Wallpapers & Icon Styles |
| :---: | :---: | :---: | :---: |
| ![Home Screen](docs/screenshots/01_home_sky_meadow.png) | ![Applications Drawer](docs/screenshots/02_find_app_drawer.png) | ![Widgets and Folder](docs/screenshots/03_widgets_and_folder.png) | ![Wallpapers and Icon Styles](docs/screenshots/04_wallpapers_and_styles.png) |

## Highlights

- **Bottom-Anchored App Tray & Find Drawer**: Floating frosted rice-paper dock (up to 5 pinned apps) paired with an integrated Classic Mac `"Find apps…"` search & All Apps drawer right in your thumb zone.
- **Seamless Modern Android Icons**: Native full-color adaptive icons by default, with one-tap live switching in the top-left `Sky` menu between **Native Full-Color**, **Classic Framed** (`1.5dp` warm-ink rim + offset shadow), and **Ghibli Tinted** (Android 13+ monochrome ink on rice paper).
- **Collapsible Classic Mac Desk Card**: Live clock, date, battery status, and next alarm inside a pinstriped Macintosh desk window with a real **WindowShade** collapse box (`⊟`).
- **Multi-Page Home & Classic Mac Folders**: Swipe cleanly across up to 6 pages, organize apps into Classic Mac Finder folders with live 2×2 previews, and long-press any app to pin, reorder, folder, inspect, or uninstall.
- **Android AppWidgets in Classic Mac Frames**: Host any installed third-party Android widget inside a collapsible, resizable Sky Atelier pinstriped frame.
- **Live System Wallpaper + 4 Bundled Ghibli Presets**: Transparent edge-to-edge theme respects your live Android system wallpaper by default, plus a built-in gallery with four hand-painted gouache presets (*Sky Atelier Meadow*, *Koriko Coast*, *Camphor Clearing*, *Bathhouse Twilight*) for one-tap preview or system application.
- **Built for Stability**: Event-driven `LauncherApps.Callback` (including work profile support), off-main-thread LRU icon caching, defensive `AppWidgetHost` lifecycle cleanup, and atomic DataStore JSON layout persistence.

## Building & Installing

Requires **JDK 17** and **Android SDK 35**.

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Install onto a connected phone via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

After installing, open **Sky Atelier** and choose **Sky → Default Home App…** to set it as your default Android launcher.
