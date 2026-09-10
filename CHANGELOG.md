# Changelog

## 1.0.1 for Minecraft 26.1.2

- Preserved NBT target dimensions and entity UUIDs, rejected replaced block entities, and prevented string truncation and character loss during editing.
- Restored HUD editing state and color previews on every close path, including screen replacement.
- Kept keyboard focus inside modal layers and honored hidden or disabled ancestors; enabled accepting text-area editors with Shift+Enter.
- Corrected repeated resizing, slider step bounds, scaled screen rectangles and double-click coordinates.
- Propagated layout invalidation, reserved grid spans and explicit cells, and measured wrapped flow rows for scrolling.
- Applied global theme opacity once across inheritance and enabled namespaced theme command arguments.
- Fixed color equality for empty sentinels, malformed hexadecimal parsing, and underscore validation in IDs.
- Added regression coverage for all review findings that can run without a Minecraft world.

## 1.0.0 for Minecraft 26.1.2

Initial release.
