# Changelog

## [5.4.8.0] - 2026-12-12

### Added
- Ported FTB Library 1.21 GUI widgets: `ModalPanel`, `DropDownMenu`, `IntTextBox`, `ToggleableButton`, `SpacerWidget`, `MultilineTextBox`, `ColorSelectorPanel`, `LowerButtonPanel`, `ManagedLayoutPanel`, `PopupMenu`, `ImageWidget`
- Ported FTB Library 1.21 utilities: `TooltipList`, `Vec2d`, `Lazy`, `MinMax`, `LRUCache`, `TimeUtils`, `SearchTerms`, `SetOfItemStack`
- Ported FTB Library 1.21 icons: `RainbowIcon`, `LazyIcon`, `EntityImageIcon`
- Added scrollable key reference screen `GuiKeyReference`
- Added `GuiHelper.getStringWidth(Theme, String)` for CJK-safe text measurement
- Added `GuiHelper.drawGradientRect` and `TextField.minWidth` / `setMinWidth`
- Added `StringUtils.isFullWidthChar` / `getEstimatedStringWidth`

### Changed
- Tooltip API migrated from `List<String>` to `TooltipList` (subtype of `ArrayList<String>`) across all widgets and wrappers
- `GuiBase.openYesNo` now opens the in-GUI `ModalPanel` instead of switching to the vanilla `GuiYesNo` screen
- Version bumped from `6.0.0` to `5.4.8.0` to follow the last official FTB Library 1.12.2 release line (`5.4.7.2`)
