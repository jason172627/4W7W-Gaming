# 4W7W Gaming

A lightweight Android gaming utility with a floating control ball. The main app screen is only the activation/start screen; feature controls are opened from the floating ball.

## Reference-driven scope

The supplied GG Game Space APK is the behavioral reference. The project independently recreates requested user-facing features; it does not redistribute GG's proprietary code or activation routines.

- Keymap editor and keymap settings.
- Macro recording, editing, trigger setup, saving/importing and playback.
- Virtual crosshair.
- Sound effects / equalizer.
- Shizuku only for touch injection required by requested features.

## Current development status

**Keymap rebuild in progress — not feature complete and not device-tested.**

The incorrect physical-keyboard mapper has been removed. The current keymap work is based on the touch-component workflow shown in the reference:

- Add a Tap Location and a Trigger Area.
- Move the Tap Location and Trigger Area independently.
- Resize the Trigger Area using its blue handles.
- Open the orange Configuration panel from the component gear.
- Trigger types: Press, Tap, Crazy Tap, Twice Tap, Release Tap.
- Tap Duration (ms), plus Tap Interval (ms) for Crazy Tap.
- Keymap Settings: Show Quick Enable Panel, Show Indicator, eight indicator colors, Indicator Alpha, and previews.
- Save locally, share the current configuration as JSON text, and import a JSON configuration file.

The JSON share/import path is a local interchange implementation; it is not yet the reference app's remote share-code service. Trigger Area injection uses a feature-only Shizuku service. Successful CI compilation does not prove that input injection works on a particular Android/HyperOS build.

Still to be completed against the reference: remaining keymap component/settings workflows (including trigger groups and macro binding), exact in-game quick-enable panel behavior, original share-code compatibility, and full macro recorder/editor/playback. Do not treat the current keymap as full GG parity.

## Floating ball and launcher

- Main screen: one Start Floating Ball action.
- The floating ball opens shortcuts to the requested features.
- The keymap quick-enable action can be hidden with Show Quick Enable Panel.
- The editor is opened over the game screen; exiting saves and activates the configured touch triggers.

## Other features

- Virtual crosshair: six designs, eight colors, size and X/Y offset.
- Sound / EQ: Android output-mix equalizer when supported by the device.
- Macro: still under development.

## Explicit exclusions — no performance tweaks

This app will not include GG performance-tweak or device-tuning features:

- No RAM cleaners, memory boosters or task killers.
- No CPU/GPU boosting, game acceleration or performance profiles.
- No network optimization.
- No automatic background-app closing.
- No screen resolution, DPI, refresh-rate or other device tuning.
- No copied GG activation process or hidden shell commands.

## Build

GitHub Actions builds a debug APK on every push to `main`.

1. Open the repository's Actions tab.
2. Open the latest Android CI run.
3. Download the `4W7W-Gaming-APK` artifact after the run succeeds.

## Package

- Application ID: `com.w7w.gaming`
- Minimum Android API: 26
- Compile SDK: 35
- Kotlin / Java target: 17

## Important

Macro automation may be restricted by individual games' terms and can carry account-enforcement risk. Review game-policy and compatibility risks before using automation in online games.
