# GG Game Space APK — inspection notes

## Confirmed from the supplied APK

The APK contains six DEX files. String and compiled-resource inspection found these areas:

### Keymap and component configuration
- `com.zjx.gamebox.plugin.mapping.keymapeditor.ComponentSettingsContainerViewImpl`
- `com.zjx.gamebox.plugin.mapping.keymapeditor.KeymapUploadPanelView`
- `com.zjx.gamebox.plugin.mapping.keymapeditor.componentsettingsview.NormalTouchComponentSettingsView`
- `com.zjx.gamebox.plugin.mapping.keymapeditor.componentsettingsview.TriggerGroupComponentSettingsView`

### Macro
- `com.zjx.gamebox.plugin.macro.MacroMenuView`
- `com.zjx.gamebox.plugin.macro.editor.view.OperationEditor`
- `com.zjx.gamebox.plugin.macro.editor.view.TimeBlockEditor`
- `com.zjx.gamebox.plugin.macro.recorder.MacroRecorderRecordingControlPanel`
- `com.zjx.gamebox.plugin.macro.recorder.MacroRecorderSaveMacroPanel`
- `com.zjx.gamebox.plugin.macro.keymapeditor.settingsview.MacroComponentSettingsView`

### Crosshair
- `com.zjx.gamebox.plugin.crosshair.CrosshairSettingsView`
- DEX strings include `CROSSHAIR_TYPE1` through `CROSSHAIR_TYPE6`.

### Shizuku activation and side effects

Method-level DEX inspection identified `ShizukuUserServiceImpl.D7()` calling a shell-command helper and embedding these commands:

- `killall -9 com.panda.mouse:i`
- `settings put global block_untrusted_touches 0`
- `killall -9 gb_native_service`

The APK also contains command strings for `wm size`, `wm size reset`, `wm density`, and `wm density reset`. These change display size/density and are explicitly forbidden in 4W7W Gaming. The activation/service implementation from GG must not be copied or invoked.

The presence of these strings is evidence that the reference APK contains system-level commands; it does not by itself prove which user action invokes every command. The safe implementation rule is therefore to write a separate, feature-only Shizuku integration and never reuse GG's activation routine.


## Crosshair settings recovered from DEX and resources

The active `CrosshairSettingsView` implementation contains:

- A show/hide switch.
- A six-option style selector. Resource labels are Circle, Circle Cross, Cross, Square Cross, Dot, and Dot Only.
- A color selector with eight choices: white, black, purple, green, red, yellow, orange, and cyan.
- Three sliders labelled Size, Horizontal Offset, and Vertical Offset. The reference backup layout exposes ranges of 5–500 for Size and -100–100 for each offset.

The backup layout also contains older controls (including hide-when-aiming and separate RGB/transparency sliders). Those are not assumed to be part of the current active settings view because the active DEX view model exposes the style selector, color selector, and three slider callbacks. 4W7W currently recreates the active controls; visual matching still requires device testing.

## Shizuku integration status

The project includes the official Shizuku API/provider and a dedicated UserService for touch down, move, up and tap injection. The same narrow input bridge is used by keymap triggers and macro recording/playback. It does not execute shell commands, kill processes, or change display/device settings. Runtime input behavior still requires testing on the target Android/HyperOS build; GG's activation routine remains excluded.


## Additional keymap and macro behavior recovered from resources

The supplied APK's resource strings confirm more than the earlier layout-only map:

### Keymap structure and controls
- Keymaps support named sub-configurations. The reference help text says components in different sub-configurations are separated and can be switched while playing from the in-game panel.
- The editor supports adding components, creating/renaming/deleting sub-configurations, saving, importing and sharing keymaps by share code, plus locking/unlocking and resetting the editor panel.
- Component families include normal touch, swipe touch, joystick, scroll, macro, and trigger-group components.
- Normal touch component trigger types include Tap, Press, Up Trigger, Down/Up, Long Press, and Crazy Tap. The resource strings describe Press as holding a touch while the binding key is down, Up Trigger as tapping on key release, and Down/Up as triggering on both key press and release.
- Trigger-group settings expose trigger key selection, trigger mode, and options for touch, touch plus volume button, volume button only, volume up, and volume down. The reference also exposes a block-original-touch setting.
- Keymap settings include indicator visibility, indicator color, and indicator alpha. A joystick radius setting is also described.

### Macro behavior
- Macro library supports create, rename, delete, import by share code, share by code, select, edit, and bind to a keymap component.
- The recorder UI includes a recording state, cancel/end actions, and a save panel with macro name.
- Macro operations include tap, swipe, finger add, multi-move, and Crazy Tap; the editor has a timeline, zoom, total duration, and a time-block editor.
- Macro trigger modes are Key down, Key up, Loop while held, and Down/up. A terminate hotkey is described.
- The macro help says a macro is added to a keymap through Add component, then selected and positioned as a trigger point.

These are source-resource descriptions, not proof that every operation has been reimplemented. They are now the target checklist for the independent implementation. Exact injection timing and device-specific compatibility still require runtime testing.

## Important reverse-engineering limitation

Class names and XML layouts do not reveal every event handler, trigger state machine, persistence format, macro timing rule, input injection behavior, or sound processing path. The relevant workflows still need method-level analysis and/or runtime observation. Do not infer missing behavior from layout names alone.

## Out of scope

Do not implement or expose performance tweaks from GG Game Space: RAM cleaning/boosting, CPU/GPU boosting, game acceleration, network optimisation, task killing, automatic background-app closing, display-size/density changes, refresh-rate changes, brightness changes, pointer-location changes, or device-tuning routines.

## Implementation rule

Recreate requested behavior independently. Do not copy proprietary implementation code. Do not ship placeholder controls as if they work. Shizuku may be used only for narrowly scoped operations required by the requested keymap/macro features; it must not be used as a route to run device-tuning or process-killing commands.
