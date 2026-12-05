# 4W7W Gaming

A native Android gaming utility for Xiaomi Pad 7 and other Android devices.

## Agreed feature scope

- Keymap Editor and Keymap Settings, recreated from the GG Game Space reference behavior.
- Macro recording, editing, trigger configuration, saving/importing and playback.
- Virtual Crosshair and its original settings.
- Sound effects and equalizer.
- Shizuku integration only where required and supported.

## Explicit exclusions — no performance tweaks

This app will **not** include GG Game Space performance-tweak features. In particular:

- No RAM cleaning, memory boosting or task killing.
- No CPU/GPU boosting, game acceleration or performance profiles.
- No network optimisation.
- No automatic background-app closing.
- No device tuning or hidden optimisation routines.

These features are excluded from the product scope, not merely hidden in the interface.

## Current status

**Early test build — not a feature-complete release.**

The Android/Kotlin project and GitHub Actions build are in place. The Virtual Crosshair has six reference-labelled designs (Circle, Circle Cross, Cross, Square Cross, Dot, Dot Only), eight color choices, size and X/Y offset controls, and a touch-through overlay. A compact draggable floating ball opens shortcuts and passes touches through everywhere outside its own menu. The keymap currently supports tap points bound to a physical keyboard, with Tap, Press, Up Trigger, Down/Up, Long Press and Crazy Tap modes; it uses a Shizuku UserService for touch injection and an AccessibilityService for key filtering. The keymap settings include target game package and indicator preferences. The Sound / EQ screen uses the device output equalizer when the device supports it. Macro recording/editor/playback is still in development. This build needs testing on the target tablet; successful compilation does not prove device-level input injection or equalizer compatibility.

## Reference-driven implementation

The supplied GG Game Space APK is being treated as a behavioral reference. The crosshair screen structure and six available drawable designs have been confirmed in the APK; exact slider/color behavior still needs further recovery. Its DEX files contain class names indicating keymap editing and settings, normal-touch and trigger-group configuration, macro recording and operation/time-block editing, crosshair settings, and Shizuku user-service integration.

Those names identify areas to investigate; they do not establish the exact behavior of every control. Each workflow must be inspected and documented before it is recreated. This project will use independent code rather than copying proprietary implementation code.

### Non-negotiable compatibility goals

- Preserve the reference app's keymap editor tools, trigger types, settings and interactions.
- Preserve keymap settings and profile behavior.
- Preserve macro recording, editing, trigger setup, saving/importing and playback behavior.
- Preserve the virtual crosshair's available styles and settings.
- Keep the sound/equalizer feature; document proposed upgrades before implementing them.
- Keep overlays and background work lean; avoid unnecessary polling and animations.
- Verify Shizuku support on the target Android/HyperOS version before relying on it.
- Do not add any performance-tweak functionality.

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
