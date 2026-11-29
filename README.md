# ShizukuTrackpad

Non-rooted Android (Kotlin, Jetpack Compose) app that turns your smartphone screen into a precision OLED trackpad and PC shortcut deck for an external monitor using **Shizuku** (`UserService`) and hidden `InputManager` APIs.

## Features

- **External Display Auto-Detection**: Queries connected displays via `DisplayManager`, automatically routes cursor & key events to the external monitor (`displayId != 0`), and supports display `0` selection for local testing.
- **Shizuku `UserService` Input Injection**:
  - Uses `org.lsposed.hiddenapibypass:hiddenapibypass` (`HiddenApiBypass.addHiddenApiExemptions("")`) inside `InputInjectorService`.
  - Routes all `MotionEvent` and `KeyEvent` instances to the target display via `setDisplayId(targetDisplayId)` reflection before calling `InputManager.getInstance().injectInputEvent(event, 0)` (ASYNC mode).
  - Maintains virtual cursor coordinates `(cursorX, cursorY)` clamped to the target display resolution (rotation-aware).
- **Multi-Touch Trackpad Gestures**:
  - **1-finger drag**: Cursor movement (`SOURCE_MOUSE` + `TOOL_TYPE_MOUSE`, `ACTION_HOVER_MOVE`).
  - **1-finger tap**: Standard left-click (`ACTION_DOWN` → `ACTION_BUTTON_PRESS` → `ACTION_BUTTON_RELEASE` → `ACTION_UP` with `BUTTON_PRIMARY`).
  - **2-finger tap**: Standard right-click (`BUTTON_SECONDARY`).
  - **2-finger drag**: Vertical & horizontal mouse wheel scrolling (`ACTION_SCROLL` with `AXIS_VSCROLL` / `AXIS_HSCROLL`, with natural scroll direction toggle).
  - **Double-tap & hold drag**: Window dragging / text selection (`BUTTON_PRIMARY` held with `ACTION_MOVE` until release).
  - **Integrated Clickpad Floor (`L | R`)**: Optional flush hardware-style bottom left/right click zones (left zone supports hold-to-drag).
- **PC Shortcut Tray & Soft Keyboard (Korean / ASCII) Integration**:
  - Collapsible tactile keycap bar (1 unified row in landscape, 2 rows in portrait) with `Esc`, `Tab`, `Ctrl+C`, `Ctrl+V`, `Alt+Tab`, `Win+D`, Sticky modifiers (`Ctrl`, `Alt`, `Shift`, `Win`), arrows, `Backspace`, and `Enter`.
  - On an external display, the phone keyboard types straight into the focused text field on the monitor (see [Typing on the monitor](#typing-on-the-monitor)).
  - Phone-screen target: invisible `BasicTextField` for direct ASCII/symbol/Backspace injection + 1-line **Korean Input Bar** (`injectPasteText` clipboard + `Ctrl+V`).
- **OLED Hardware UI**:
  - Pure `#000000` trackpad canvas, `FLAG_KEEP_SCREEN_ON` toggle, DPI sensitivity multiplier (`0.5x ~ 3.0x`) in Settings bottom sheet, and custom monochrome-ready Android Adaptive Icon.

## Requirements

- Android 10 (API 29) or higher
- [Shizuku](https://shizuku.rikka.app/) installed and running (Wireless Debugging or ADB, no root required)

## Install

Download the latest `ShizukuTrackpad-vX.Y.Z.apk` from [Releases](https://github.com/HPotty36/ShizukuTrackpad/releases), install it, start Shizuku, and grant permission from the top bar in the app.

## Virtual touchpad (external displays)

When an external display is selected, the app creates a virtual HID precision touchpad through `/dev/uhid` (from the Shizuku UserService, which runs as the shell user) and binds it to that display. Raw finger positions from the phone screen are forwarded as touchpad frames, so Android handles everything exactly as for a physically connected touchpad: the system mouse pointer, pointer acceleration, tap to click, two-finger scroll with fling, pinch zoom, and three/four-finger gestures. The L / R clickpad buttons act as the touchpad's physical buttons.

Pointer speed, scroll direction, tap to click and tap dragging in the app's settings are Android's own touchpad settings (Settings → System → Touchpad). On the phone's own screen, or if the virtual touchpad cannot be created, the app falls back to injecting mouse events directly (no system pointer).

### Typing on the monitor

While the touchpad drives an external display, that display's keyboard opens on the phone (`IWindowManager.setDisplayImePolicy(…, DISPLAY_IME_POLICY_FALLBACK_DISPLAY)`; the previous policy is restored when the touchpad stops). Click a text field on the monitor and the phone keyboard comes up, connected straight to that field: every letter appears as you type, Hangul composes in place, and suggestions work, as with a tablet and a keyboard.

For that, the app's window stops taking focus while the touchpad is active (`FLAG_NOT_FOCUSABLE`), so touching the pad never pulls focus off the monitor. A 1 px untouchable focusable window takes keys aimed at the phone screen instead (Back closes the keyboard first, then leaves the app as usual). If the policy cannot be set on a ROM, the app keeps its own keyboard bar.

## In-app updates

Release builds check GitHub Releases once a day on launch (and on demand from **Settings → 앱 업데이트**). When a newer version exists, a banner offers to download it; the APK is checked (size, SHA-256 digest, package name, versionCode, signing key) and handed to the Android system installer, where you confirm the update. The first time, Android asks you to allow installs from this app.

Debug builds use the `com.shizukutrackpad.app.debug` package and do not self-update.

## Build

```bash
./gradlew :app:assembleDebug     # debug build, installs alongside the release app
./gradlew :app:assembleRelease   # release build (signed when signing is configured)
```

Local release signing reads a git-ignored `keystore.properties` at the project root:

```properties
storeFile=/absolute/path/to/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

## Releasing

Push a tag such as `v1.2.0`. CI builds the release APK with `versionName` taken from the tag and `versionCode` from the workflow run number, signs it with the key stored in the repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`, and publishes it as a GitHub Release. Every release must use the same key, or installed apps cannot update.
