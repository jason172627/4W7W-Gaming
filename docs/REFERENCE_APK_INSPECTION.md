# GG Game Space APK — inspection notes

## What has been confirmed from the supplied APK

The APK contains six DEX files. String inspection found these application classes:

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
- DEX strings also include `CROSSHAIR_TYPE1` through `CROSSHAIR_TYPE6`.

### Shizuku
- `com.zjx.gamebox.adb.activation.ShizukuUserServiceImpl`
- `com.zjx.gamebox.ui.activation.ShizukuActivationActivity`
- `com.zjx.gamebox.ui.activation.ShizukuActivationActivityLegacy`

## Important limitation

Class-name discovery is not behavioral reverse engineering. It does not reveal every setting, gesture, trigger rule, file format, macro timing rule, or runtime permission path. These must be recovered by deeper method/resource inspection and then checked against the running reference app.

## Out of scope

Do not implement or expose performance tweaks from GG Game Space: RAM cleaning/boosting, CPU/GPU boosting, game acceleration, network optimisation, task killing, automatic background-app closing, or device-tuning routines.
