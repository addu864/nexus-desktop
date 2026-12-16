# Compatibility notes

Nexus Desktop targets Android 10 (API 29) to Android 15 (API 35). It was built and unit/UI-tested on the JVM (Robolectric), not on physical devices. Please report what you find on yours.

## Screen sizes

| Screen | What changes |
|---|---|
| Phone portrait (< 600 dp wide) | Nexus windows open maximized when the desktop is narrower than 480 dp or shorter than 420 dp; the taskbar shows the time without the date; Start fills the width (up to 420 dp). |
| Phone landscape / small tablet (600–839 dp) | Floating windows, date shown, Start up to 440 dp. |
| Tablet, foldable unfolded, external display (≥ 840 dp) | Floating windows, Start up to 480 dp. Use the Compact / Spacious grid settings to taste. |

Windows are shrunk and pulled back on screen when the desktop size changes (rotation, fold, split screen, display change). The activity handles rotation and resizing itself (`configChanges`), and ViewModels keep state across any recreation.

## Process death

Android may kill Nexus in the background. On return:
- open Nexus windows (kind, position, size, minimized/maximized) are restored from saved state;
- desktop icons, pins, favourites, wallpaper, settings, notes and picked folders are in DataStore and always come back;
- the file manager reopens at its Locations page (the folder you were in isn't restored);
- "opened this session" taskbar hints start empty again.

## Missing hardware or features

| Missing | Behaviour |
|---|---|
| NFC | The NFC quick-settings tile is hidden. |
| Freeform windows | No "Open in window"; the setting is disabled with an explanation; apps open full screen. |
| Battery (TV boxes, some tablets) | The battery indicator is hidden. |
| Mouse / keyboard | Everything is reachable by touch; shortcuts and right-click are extras. |
| Settings panels (some OEM builds) | Quick-settings tiles fall back to the full Settings page, then show a message. |
| Usage access screen (some Android Go / OEM builds) | Nexus says the screen isn't available; taskbar hints fall back to "opened this session". |
| Blur (Android 10–11) | Blur slider disabled. |

## Manufacturer quirks (known from other third-party launchers)

- **Xiaomi / Redmi / POCO (MIUI, HyperOS):** the default Home app setting may reset after updates; some builds restrict third-party launchers' gesture navigation (system gestures may fall back to buttons). Freeform windows are offered by the system's own "floating windows", not to other apps.
- **Samsung (One UI):** Samsung DeX provides real freeform windows, so "Open in window" can work there. One UI may block gesture navigation with third-party launchers on older versions. Good Lock / Home Up settings don't apply.
- **OnePlus / OPPO / realme (OxygenOS / ColorOS):** set the default via Settings → Apps → Default apps → Home screen. Aggressive battery management can kill background apps faster, which Nexus can't prevent.
- **Huawei / Honor (EMUI):** may ask to confirm the launcher change repeatedly; some builds limit Usage access.
- **Pixel (Android 14+):** desktop windowing on tablets/external displays may enable freeform support; Meta key shortcuts can be taken by the system.
- **Android Go / low-RAM devices:** app icons are loaded into memory at 48 dp; with several hundred apps this can use tens of MB.

## Performance

- Release and "optimized" builds use R8 (code shrinking, optimization) and resource shrinking: about 3 MB instead of about 29 MB for the debug APK.
- Why the debug APK is big: it contains un-shrunk Compose, Material 3, Coil and Kotlin libraries, and because minSdk is 29 the build stores DEX files uncompressed in the APK (so Android can map them directly), which inflates the download size.
- `androidx.profileinstaller` installs the baseline profiles that ship inside Compose and other AndroidX libraries, which speeds up first launches of release builds. A Nexus-specific baseline profile needs a device or emulator to record and isn't included.

## v1.1.0 notes

- **Android 10–11 (API 29–30):** acrylic panels use a translucent tint (no blur). Everything else works the same.
- **Android 12+ (API 31+):** panels blur the wallpaper behind them, and Material You doesn't change Nexus's accent: pick one under Personalization.
- **Theme:** "Use system setting" follows the device dark theme live.
- **Bluetooth state** on Android 12+ is read without the `BLUETOOTH_CONNECT` permission where possible; when the system hides it, the tray shows "Unavailable" and links to Bluetooth settings.
- **Connected input devices** (Settings › Bluetooth & devices) lists external keyboards, mice, touchpads and controllers reported by `InputManager`.

## v1.2.0 notes
- Anime themes work on Android 10+ (minSdk 29). Theme wallpapers are drawn in code at the screen's real size, so they fit phones, tablets, foldables and external displays in any orientation.
- The glass panels use a real blur on Android 12+. Android 10–11 get a nearly opaque tint so text stays readable over busy wallpapers such as the wanted poster.
- Custom theme wallpapers use the system photo picker (Android 11+ through the Play-services backport, otherwise the document picker) or SAF *Browse files*.
- Lite edition: on Android 11+ File Explorer works only with folders you pick (SAF). Brightness dims only the Nexus window, and usage hints and the media card aren't available.
- Verified on the Android 11 emulator (2560×1800, 320 dpi): theme switching, Start, Quick Settings, File Explorer, desktop menu, wallpaper picker and persistence after a force-stop.
