# Changelog

## [1.12.2-port] - 2026-12-12

### Added
- Ported FTB Library 1.21 GUI widgets: `ModalPanel`, `DropDownMenu`, `IntTextBox`, `ToggleableButton`, `SpacerWidget`, `MultilineTextBox`, `ColorSelectorPanel`, `LowerButtonPanel`, `ManagedLayoutPanel`, `PopupMenu`
- Ported FTB Library 1.21 utilities: `TooltipList`, `Vec2d`, `Lazy`, `MinMax`, `LRUCache`, `TimeUtils`, `SearchTerms`, `SetOfItemStack`
- Ported FTB Library 1.21 icons: `RainbowIcon`, `LazyIcon`, `EntityImageIcon`
- Added key reference screen (`GuiKeyReference`) for both FTB Library and FTB Quests
- Added `TooltipContextMenuItem` for context menu items with extra tooltip lines
- Added inline images in quest descriptions, syntax `{image:<icon> width:100 height:100 align:center fit:true}` (rendered by `DescriptionImage` + `ImageWidget`)
- Added theme properties: `selected_chapter_highlight_1`, `selected_chapter_highlight_2`, `quest_not_started_color`, `checkmark_task_active`, `checkmark_task_inactive`, `key_reference_background`

### Changed
- Tooltip API migrated from `List<String>` to `TooltipList` across all widgets (52 files)
- Chapter list and quest view widths now use CJK-safe text measurement (`GuiHelper.getStringWidth`), so Chinese titles are no longer clipped
- Chapter rows reserve space for their icon when computing width
- Task, reward and quest tooltips are split into groups with blank lines

### Fixed
- Buttons that did not update until the screen was reopened: auto-pin, task progress, progress reset/complete, team change, reward claiming and completion toast now refresh the open quest screen through `ClientQuestFile.refreshOpenGui()`
- Auto-pin button state was never refreshed because only the bottom button panel was rebuilt

## [1.0.0] - 2023-09-15

### Added
- This is a default template changelog that follows the [KeepAChangelog Convention](https://keepachangelog.com/en/1.1.0/)