# Changelog

## 1.0.1 for Minecraft 1.21.1

- Preserved NBT target dimensions and entity UUIDs, reject replaced block entities, and ensure strings end without truncation or character loss.
- Restored HUD editing state and color previews on every close path, including screen replacement.
- Keep keyboard focus inside modal layers and honor hidden or disabled
- accept text-area editors with Shift+Enter.
- Correct repeated resizing, slider step bounds, scaled screen rectangles and double-click coordinates.
- Propagated layout invalidation, reserved grid spans and specific cells as well as and measured wrapped rows for scrolling.
- Properly Applied global theme opacity once across inheritance.
- Fixed color equality for empty sentinels, malformed hexadecimal parsing, and underscore validation in IDs.
- Add regression coverage for all review findings that can run without a Minecraft world.

## 1.0.0 for Minecraft 1.21.1

First release.

- GUI toolkit: retained widget tree with local coordinates, themes driven by color tokens, five layouts,
  draggable and resizable windows, modal and popup layers, context menus, toasts, confirm dialogs and a
  color picker.
- Around forty widgets, including buttons, text fields, a multi-line text area, lists, paged grids, scroll
  panels, tab panels, progress bars, fluid gauges, graphs, entity views and a 3D viewport.
- Screen bases for plain screens, container screens and three-region forms, with parent-screen navigation,
  cursor shapes, double-click detection and deferred tooltips.
- HUD element registry with an in-game layout editor, saved to `config/bblib/hud.json`.
- Themes from code, resource packs and `config/bblib/themes.json`, switchable with `/bblib theme`.
- Utility layer: RGBA color type with palettes, math and chunk helpers, chat-format-code parser, custom
  named text colors, item and fluid keys, search terms and network codec helpers.
- NBT editor for items, block entities, entities and players through `/bblib nbtedit`, with a public
  response handler registry.
- JEI integration: ingredient under the mouse on any library screen, plus ghost ingredient targets.
- Menu helpers: typed `ContainerData` syncing, button id allocation and a generic menu action payload.
