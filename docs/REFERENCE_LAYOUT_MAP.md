# Reference APK layout inspection

This document records UI structure confirmed directly from the supplied GG Game Space APK's compiled Android XML resources. It is a reverse-engineering aid, not a claim that the app's runtime behavior has been fully recovered.

## Confirmed resource layouts

- `keymap_settings_view.xml`: the keymap settings screen is a dedicated `MappingSettingsView` containing a table-based settings UI.
- `normal_touch_point_settings_view.xml`: normal touch-point editor has a segmented selector with five choices, two slider-with-buttons controls, and associated labels/icons. The exact labels and runtime meaning still need method/resource-table mapping.
- `trigger_group_component_settings_view.xml`: trigger-group editor has a header, trigger/group selection controls, an action button, and additional settings content. The full option semantics still need runtime inspection.
- `macro_component_settings_view.xml`: macro keymap component settings use a table-based settings UI.
- `macro_menu_view.xml`: macro menu is a multi-panel layout with a table and bottom action controls.
- `macro_recorder_recording_control_panel.xml`: recording panel contains a status/title field, a primary action button, and a secondary status/instruction field.
- `macro_recorder_save_macro_panel.xml`: save panel contains a name field and two action buttons.
- `macro_editor_operation_editor.xml`: operation editor contains multiple configurable rows, sliders, and a time-block editor. This confirms the editor is more than a simple tap-sequence list.
- `macro_editor_web_view.xml`: a WebView is part of the macro editor UI.
- `crosshair_settings_view.xml`: crosshair settings use a table-based settings UI.
- `sound_effect_settings_view.xml`: sound settings contain an enable switch, a table-based settings UI, and a primary action button.
- `floating_ball.xml`: the floating ball is a dedicated custom view with an image child.

## Important limitations

The APK's compiled XML layouts establish which controls and custom views exist, but do not reveal event handlers, persistence formats, macro execution timing, trigger state machines, key injection behavior, or the exact Shizuku service protocol. Those require method-level DEX analysis and/or runtime observation. The current analysis environment does not have JADX, apktool, baksmali, or a DEX decompiler installed, and package installation is unavailable. Do not infer missing behavior from layout names alone.

## Implementation rule

Recreate the behavior independently. Do not copy proprietary implementation code. Do not ship placeholder controls as if they work. No performance-tweak, memory-cleaner, CPU/GPU-boost, network-optimization, or background-app-killing functionality is in scope.
