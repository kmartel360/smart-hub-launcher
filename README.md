# Smart Hub Launcher

A standalone native Android 15+ tablet launcher (Kotlin + Jetpack Compose + Material 3 Adaptive) built to recreate and modernize the **Lenovo Smart Hub / Smart Display** experience — tailored for the **Lenovo Tab Plus** (11.5" 16:10 display, built-in kickstand, 8× JBL speakers).

## Highlights

- **Native Android 15+ Home Launcher (`CATEGORY_HOME`)** powered by `LauncherApps` (multi-profile / Private Space aware), `RoleManager.ROLE_HOME`, edge-to-edge `WindowInsets.safeDrawing`, and Predictive Back.
- **Persistent Tablet Chrome on Every Page:**
  - **Bottom-left Quick Access `Apps` button:** Expands into 5 user-selected Quick Apps (with an inline **Edit 5** picker) plus a **More Apps** button opening the full searchable App Drawer.
  - **Bottom `Ask Gemini` bar & Page Switcher:** Local quick commands (timers, Spotify/YouTube Music search playback, Smart Home device toggling, app launching, Ambient Mode), Voice Assist / Gemini app handoff, and tappable page pills.
- **Swipeable Customizable Multi-Page Dashboard (`HorizontalPager`):**
  - Default pages: **Home** (Clock, Weather, Google Calendar, Small Now Playing, Tasks & Quick Timers), **Music** (Left Hero Music Widget + Right **Up Next** / **Live Synced LRCLIB Lyrics**), and **Smart Home** (Small Now Playing + Smart Home Tile Grid).
  - Tap **Edit Page** on any page to rename it, toggle/reorder any of the 7 widgets, or add/remove custom pages.
- **Ambient / Dock Display (`DreamService` + In-App Standby):**
  - 5 switchable themes: **Pure Black**, **Obsidian Frost**, **Warm Dusk**, **Sky Reactive** (live weather backdrop + animated rain), and **Night Auto-Dim** (ambient light sensor + 60s pixel shift).
  - Global **Flat Square (`0dp`)** vs. **Rounded Glass** surface style toggle.
  - Toggleable Ambient widgets (Weather, Google Calendar, Tasks, Auto-appearing Now Playing, Alarm/Timer pills) + **Pure Clock-Only** centered mode.
- **Universal Now Playing (Spotify, YouTube Music, Cast):** `NotificationListenerService` + `MediaSessionManager` with album art, live scrub bar, synced JBL volume slider, multi-session switching, and live synced lyrics via LRCLIB.
- **Smart Home Controls:** User-selectable provider (**Home Assistant** local REST API with lights/dimmers, switches, fans, climate, scenes, locks; **Demo Tiles**; and **Google Home** companion slot).

## Toolchain

- **Gradle:** `9.6.0`
- **Android Gradle Plugin:** `9.5.0` (built-in Kotlin)
- **JDK:** `17`
- **Kotlin / Compose:** Kotlin `2.4.0`, Compose BOM `2026.11.01`, Material 3 Adaptive `1.3.0`
- **Android SDK:** `minSdk = 35` (Android 15), `targetSdk = 36`, `compileSdk = 37.1`

## Build & Install

```powershell
# Run unit tests & build debug APK (on Windows over WSL drive, use an NTFS project cache dir)
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.17.10-hotspot'
.\gradlew.bat --project-cache-dir "$env:USERPROFILE\.gradle\project-caches\smart-hub-launcher" testDebugUnitTest assembleDebug

# Install onto tablet via ADB
adb install -r .\app\build\outputs\apk\debug\smart-hub-launcher-debug.apk
```
