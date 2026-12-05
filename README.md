# 4W7W Gaming

A native Android gaming utility for Xiaomi Pad 7 and other Android devices.

## Current status

**Foundation only — not a feature-complete release.**

The first commit establishes the Android/Kotlin project, a lightweight native home screen, and a GitHub Actions debug-APK build. The Keymap Editor, Keymap Settings, Macro, Virtual Crosshair, sound effects/equalizer, overlay controls, and Shizuku integration are not yet implemented.

## Reference-driven implementation

The supplied GG Game Space APK is being treated as a behavioral reference. Its package contains code components whose names indicate keymap editing and settings, normal-touch and trigger-group configuration, macro recording and operation/time-block editing, crosshair settings, and Shizuku user-service integration.

Those names identify areas to investigate; they do not by themselves establish the exact behavior of every control. Each workflow must be inspected and documented before it is recreated. This project will use independent code rather than copying proprietary implementation code.

### Non-negotiable compatibility goals

- Preserve the reference app's keymap editor tools, trigger types, settings, and interactions.
- Preserve keymap settings and profile behavior.
- Preserve macro recording, editing, trigger setup, saving/importing, and playback behavior.
- Preserve the virtual crosshair's available styles and settings.
- Keep the sound/equalizer feature, with any proposed changes documented before implementation.
- Keep the overlay and background work lean; avoid unnecessary polling and animations.
- Verify Shizuku support on the target Android/HyperOS version before relying on it.

## Build

GitHub Actions builds a debug APK on every push to main.

1. Open the repository's Actions tab.
2. Open the latest Android CI run.
3. Download the 4W7W-Gaming-APK artifact after the run succeeds.

## Package

- Application ID: com.w7w.gaming
- Minimum Android API: 26
- Compile SDK: 35
- Kotlin / Java target: 17

## Important

Macro automation may be restricted by individual games' terms and can carry account enforcement risk. Compatibility and game-policy risks should be reviewed before using automation in online games.
