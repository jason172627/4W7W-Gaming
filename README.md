# 4W7W Gaming

A lightweight Android gaming utility built around the requested GG Game Space feature set, independently implemented and branded 4W7W-Gaming.

## Feature scope

- Floating game-control ball and radial feature menu.
- Tap Location + Trigger Button keymap editor.
- Keymap settings and five touch-trigger modes.
- Macro recorder, library, timeline editor, playback, looping, trigger modes, and binding to a keymap trigger.
- Virtual crosshair with six styles, eight colors, size and X/Y offsets.
- Sound-effect equalizer using Android's supported Equalizer effect.

The project does not redistribute GG's proprietary code or assets. It recreates behavior independently. Exact visual and behavioral parity still requires comparison on the same device and reference-app version.

## Macro workflow

1. Open Macro from the floating menu.
2. Create a named recording. The full-screen capture layer forwards touches through the feature-only Shizuku input bridge while recording touch timing and positions.
3. Tap the on-screen STOP control or the Stop recording notification action.
4. Select the saved macro to play, rename, edit its timeline, add tap/swipe/finger-add/multi-move/crazy-tap operations, or delete it.
5. Select a trigger mode: Key down, Key up, Loop while held, or Down/up.
6. Bind the selected macro to an existing keymap trigger.

Macros can be shared/imported as 4W7W JSON. This is a local interchange format, not GG's remote share-code service. Recorded multi-touch sequences are captured as pointer events; manually added timeline operations currently create single-finger tap/swipe patterns.

## Keymap workflow

- Add Component creates a paired Tap Location and Trigger Button.
- The two controls can be positioned independently; the trigger control can be resized. The editor can be locked to prevent accidental movement.
- The component configuration panel exposes Press, Tap, Crazy Tap, Twice Tap and Release Tap, plus duration/interval controls.
- A saved macro can be bound to an existing trigger from the Macro screen.
- Keymap files can be shared/imported as JSON. Named local configurations can be created, renamed, deleted and switched in the editor. When enabled, a small in-game quick panel cycles between saved configurations. GG's remote share-code service and its exact quick-enable panel design are not reproduced.

## Crosshair and sound effect

- Crosshair selector order: Circle, Circle Cross, Cross, Square Cross, Dot, Dot Only.
- Crosshair colors: white, black, purple, green, red, yellow, orange and cyan.
- Size and horizontal/vertical offsets are adjustable.
- Sound effect exposes the device's available equalizer bands and their gain sliders. Availability and effect routing depend on Android's audio implementation and the device.

## Explicit exclusions — no performance tweaks

4W7W-Gaming deliberately excludes all device-tuning and performance-boosting functionality:

- No RAM cleaners, memory boosters or task killers.
- No CPU/GPU boosting, game acceleration or performance profiles.
- No network optimization.
- No automatic background-app closing.
- No screen resolution, DPI, refresh-rate or other device tuning.
- No copied GG activation routine or hidden shell commands.

Shizuku is used only for touch input required by keymap and macro features. The app does not run GG's activation commands.

## Build

GitHub Actions builds a debug APK on pushes to `main`.

1. Open the repository's Actions tab.
2. Open the latest Android CI run.
3. Download the `4W7W-Gaming-APK` artifact after the run succeeds.

## Package

- Application ID: `com.w7w.gaming`
- Minimum Android API: 26
- Compile SDK: 35
- Kotlin / Java target: 17

## Testing status and limitations

A successful CI build confirms compilation only. It does not verify Shizuku touch injection, full-screen recording passthrough, timing accuracy, overlay behavior, equalizer routing, or compatibility with a specific Android/HyperOS version. These need to be tested on the target tablet.

Macro automation may be restricted by individual games' terms and can carry account-enforcement risk. Use it only where permitted.
