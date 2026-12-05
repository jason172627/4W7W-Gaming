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

The project now includes the official Shizuku API/provider and a permission-connection screen. At this stage it only checks the Shizuku binder and requests app permission. It does not start a UserService or execute shell commands yet. Any future service must be limited to input operations genuinely needed by keymap/macro features; GG's activation routine remains excluded.

## Important reverse-engineering limitation

Class names and XML layouts do not reveal every event handler, trigger state machine, persistence format, macro timing rule, input injection behavior, or sound processing path. The relevant workflows still need method-level analysis and/or runtime observation. Do not infer missing behavior from layout names alone.

## Out of scope

Do not implement or expose performance tweaks from GG Game Space: RAM cleaning/boosting, CPU/GPU boosting, game acceleration, network optimisation, task killing, automatic background-app closing, display-size/density changes, refresh-rate changes, brightness changes, pointer-location changes, or device-tuning routines.

## Implementation rule

Recreate requested behavior independently. Do not copy proprietary implementation code. Do not ship placeholder controls as if they work. Shizuku may be used only for narrowly scoped operations required by the requested keymap/macro features; it must not be used as a route to run device-tuning or process-killing commands.
