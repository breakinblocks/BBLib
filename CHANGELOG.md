# Changelog

## 1.0.16 for Minecraft 26.4.1

- Fixed text in buttons, fields, rows and other controls sitting one pixel too high when the control has an odd height.
- Fixed `Badge` text drawing past the badge's edges. Text that does not fit is now shortened, and hovering the badge shows all of it.
- Fixed uneven, hard to read text in labels that use `shrinkToFit`. They now only shrink to sizes that match the screen's pixels. Text that would get too small is shortened instead, and hovering the label shows all of it.
- Fixed centered and right-aligned labels being out of place in themes that set their own font.
- Added `UiGraphics.shorten(Component, int)`, which shortens text to a width and keeps its colors and links, and `TextUtil.centerY(int)`, which centers a line of text by its capital letters.

## 1.0.15 for Minecraft 26.4.1

- Ported to Minecraft 26.4.1 with the same features and fixes as 1.0.15 for Minecraft 26.4.
- The NeoForge build needs NeoForge 26.4.1.9-beta or newer, since NeoForge for 26.4.1 has no stable release yet.
- The Fabric build needs Fabric API 0.170.1+26.4.1 or newer.
- Fixed `/bblib nbtedit` stopping worlds and servers from loading. Minecraft 26.4 and newer reject command permission checks that are not a `PermissionProviderCheck`.
- Fixed the suggestions on `/bblib theme` causing an error on NeoForge clients when joining a world.
- Fixed dragging ingredients from JEI onto BBLib screens, which never worked, and the "Caught an error from mod plugin" error JEI logged about it when joining a world.

## 1.0.14 for Minecraft 26.4

- Fixed a crash in the UI inspector when hovering a button that has no explicit control size.

## 1.0.13 for Minecraft 26.4

- Fixed a crash when rendering screens with deeply nested panels.

## 1.0.12 for Minecraft 26.4

- Fixed text fields, text areas, search boxes and `Prompt.text` not accepting typed characters. Minecraft 26.4 only sends typed text while a control has asked for it, and BBLib never asked.
- Fixed container screens reacting to the inventory, hotbar, pick and drop keys while typing in a text field, which closed the screen or moved items. `BBScreen`s that close on the inventory key no longer close while typing either.
- Added `Widget.acceptsTextInput()`. Custom widgets that override `onCharTyped` need to return `true` from it to receive typed characters.

## 1.0.11 for Minecraft 26.4

- Added surface recipes. Every themed shape (windows, panels, cards, buttons, fields, tabs, sliders, toasts and the rest) is now drawn from a named surface whose fill, border, corners, shadow, focus ring, text color and per-state changes come from the theme. Themes can override any surface in a `surfaces` block, and dotted variants such as `button.primary` start from their parent. The `flat`, `bevel` and `vanilla` looks are unchanged.
- Added three theme styles: `soft` (pixel-rounded corners and soft shadows), `brutal` (chamfered corners, thick borders, hard offset shadows) and `glass` (translucent fills and light borders).
- Added corner modes (`square`, `chamfer`, `pixel`, `smooth`), radius tokens (`xs` to `xl` and `full`), shadows, focus rings, gradient, dither and tiled texture fills, and an enchantment glint. `smooth` corners are anti-aliased at the real screen resolution.
- Added color tokens for backgrounds, cards, popovers, primary, secondary, muted, destructive, border, input, ring, shadow, highlight and link colors. Themes that do not set them get values worked out from their existing colors.
- Added `ThemeSeed` and a `seed` key in theme JSON, which build a full palette from a background, foreground and primary color.
- Added a `corners` key and `font` key to theme JSON. The font is used for every text draw in BBLib screens.
- Added built-in themes `bblib:soft`, `soft_light`, `soft_hd`, `brutal`, `glass`, `parchment`, `deepslate`, `oak` and `obsidian`.
- Added theme scoping on widgets: `themeOverride(...)`, `token(...)`, `tokens(...)` and `themeStyle(...)` change the theme for a widget and everything inside it.
- Added button variants (`primary`, `secondary`, `outline`, `ghost`, `destructive`, `link`) and sizes (`ControlSize`), tab styles (`underline` with a sliding indicator, `pill`), `Label.textSize(...)`, and `card` and `popover` panel chromes. Radio buttons now draw as circles in themes with rounded corners.
- Added `Motion`: hover colors fade, checkboxes and switches animate, and windows and dialogs fade and scale in. The theme `motion` metric sets the speed, and `reduce_motion` and `motion_speed` in `config/bblib/themes.json` slow or turn off all of it.
- Added `blur_background` as a theme flag. `bblib:glass` uses it.
- Added widgets: `Card`, `Badge`, `Switch`, `Avatar`, `Alert`, `Kbd`, `Skeleton`, `EmptyState`, `Breadcrumb`, `Stepper`, `Accordion`, `DataTable`, `Sheet`, `Popover`, `HoverCard`, `CommandPalette`, `Icon` and a labelled `Separator`.
- Added `Icons`, a set of 24 tintable pixel icons.
- Added the theme playground (`/bblib playground`, and in the demo's View menu): change the style, corners, radius, motion and colors of any theme with a live preview of every component, then copy the JSON or save it as the default theme.
- Added the new widgets, button variants and sizes, tab styles, text sizes and chromes to the UI editor and `JavaExporter`.
- Made the Figma importer read component variant properties (`Variant=Primary`, `Size=Small`) onto matching widget properties, and turn rounded frames with a drop shadow into cards.
- Made the layout inspector show a widget's surface kind, corner mode, radius, variant and any scoped theme.

## 1.0.10 for Minecraft 26.4

- Ported to Minecraft 26.4 with the same features and fixes as 1.0.10 for Minecraft 26.3.
- The NeoForge build needs NeoForge 26.4.0.16-beta or newer, since NeoForge for 26.4 has no stable release yet.
- `BBScreen` and `BBContainerScreen` follow the 26.4 render methods, which take only the `GuiGraphicsExtractor`. Subclasses that override `extractRenderState` or `extractBackground` read the mouse position and partial tick from the graphics object. `renderOverlay` keeps its arguments.
- Added `int`, `float` and `double` overloads of `MathUtil.clamp`, because 26.4 removed `Mth.clamp`. Like `Mth.clamp`, they return the lower bound when it is above the upper bound, where `Math.clamp` throws.

## 1.0.10 for Minecraft 26.3

- Ported to Minecraft 26.3 with the same features and fixes as 1.0.10 for Minecraft 26.2.
- Minecraft 26.3 reads input through SDL in place of GLFW. Widgets still receive `0` for a left click, `1` for right and `2` for middle; the new `MouseButtons` class holds those values and converts a vanilla button with `fromInput`. Key codes are now SDL scancodes, so compare them with `InputConstants.KEY_*` and not raw GLFW numbers.
- `CursorType.glfwShape()` is replaced by `CursorType.systemCursor()`, which returns the game's cursor for that shape.
- Fixed Shift+Enter not accepting a form when only the right Shift key is held.

## 1.0.10 for Minecraft 26.2

- Ported to Minecraft 26.2 with the same features and fixes as 1.0.10 for Minecraft 26.1.2.
- `Viewport3D.Renderer` no longer takes a buffer source, because 26.2 removed it from picture-in-picture rendering. Renderers now receive `(pose, collector, partialTick)` and submit through the `SubmitNodeCollector`.
- `ViewportRenderer` has a no-argument constructor.

## 1.0.10 for Minecraft 26.1.2

- Fixed controls losing unsaved edits when a child screen closes and the parent returns at the same size.
- Added `TextArea.onCommit(...)` for valid multiline edits on focus loss or form submission. Use `commitOnFocusLoss(false)` to defer the callback.
- Added F7 and a View menu option to toggle the layout inspector while editing a layout.

## 1.0.9 for Minecraft 26.1.2

- Fixed `IdField` reverting a selection from the registry picker when its panel refreshes.

## 1.0.8 for Minecraft 26.1.2

- Fixed `ListView` and `ListEditor` rows becoming unreachable when the list is taller than its parent. Clicks only reach a widget inside its parent's bounds, so rows past the parent's edge were drawn but could not be clicked or scrolled to. A list now scrolls inside the part of itself that can be reached, measured up to the nearest `ScrollPanel`. Added `ListView.frame()` for that area.
- Fixed `ListView` leaving the bottom 2 pixels of the last row hidden when the arrow keys or End select it.
- Added `Overflow`, with `reachable(widget)`, `overflowsParent(widget)` and `parentSpace(widget)`.
- Added a warning to the log in a development environment when a layout places a widget past its parent's bounds outside a `ScrollPanel`. It names both widgets and their ids, and is logged once per case. `Panel.overflowWarnings(false)` turns it off for a panel and everything inside it.
- Made the UI editor outline in red any widget that extends past its parent, and add "(overflows parent)" to the selected widget's label.
- Added `Panel.scrollsContent()`, which `ScrollPanel` returns true for.
- Fixed the form page of the `/bblib demo` screen, whose lower rows could not be clicked after scrolling down.

## 1.0.7 for Minecraft 26.1.2

- Fixed the UI editor focusing a text area, text field or other control in the layout on a double-click, or on Tab, while not previewing. A double-click now reaches only the canvas, and Tab skips the layout's widgets. Added `Panel.passesInputToChildren()`, which `UiRoot` and focus cycling respect.
- Made `Label` and `TextBlock` act on clicks over styled text: open-URL links (through the vanilla confirm screen), run-command and copy-to-clipboard click events. Linked text shows a hand cursor and a tooltip with the URL, or the text's own hover text.
- Added `TextLinks`, with `link(label, url)` for an underlined link component plus helpers to find, click and describe the style under the mouse.
- Added a `link` type to UI layouts and a Link entry to the UI editor's palette, with `text` and `url`. `JavaExporter` writes it as `new Label(TextLinks.link(...))`.

## 1.0.6 for Minecraft 26.1.2

- Fixed context menus sending mouse input only to the newest submenu. Moving back to a parent menu did nothing, so a second submenu would not open, and a click on the parent closed the whole menu. In the UI editor this broke Convert to form window and every other right-click entry below Add child.
- Made hovering a plain entry in a context menu close any submenu that menu has open.

## 1.0.5 for Minecraft 26.1.2

- Fixed `TabPanel` measuring itself from its children's last bounds and leaving out its tab strip, which made a tab panel without a fixed height shrink on each layout pass until its tabs could not be clicked.
- Made `FormWindow.add(...)` put the widget in `main()`. Before, a widget added to the form itself was placed at the top left corner, over the title bar.
- Fixed `FormWindow` applying its border inset twice, which pushed the title bar and main area 2 pixels down and the bottom bar 2 pixels past the window's edge.
- Added a `toggle` type to UI layouts and a Toggle button entry to the UI editor's palette, with `label` and `on`. `JavaExporter` writes it as a `ToggleButton`.
- Made `ToggleButton` show its pressed state without needing `bind`, `onToggle` or `initial` first.

## 1.0.4 for Minecraft 26.1.2

- Added Alt+drag on the handles of a widget in a table or grid cell, which sizes the widget inside the cell instead of changing its span.
- Added Fill cell to the UI editor's Edit and right-click menus, with the F key, to switch the selected cell widgets between filling their cells and their natural size.
- Replaced the `anchor` dropdown in the UI editor's property panel with a 3 by 3 picker. For widgets in cells, picking an anchor or sizing the widget turns `fill` off, and ticking `fill` clears `width` and `height`.
- Added a `formwindow` type to UI layouts and a Form window entry to the UI editor's palette. It builds a `FormWindow`, with `title`, `closeButton`, `searchBox`, `bottomBar`, `acceptText` and `cancelText`, and its layout fields and `padding` apply to the scrolling main area that holds its children. `JavaExporter` writes it with `main().add(...)`.
- Added Convert to form window and Convert to window to the UI editor's Edit and right-click menus. Conversion keeps the title, layout and children.
- Made `LayoutScreen` close on Accept and Cancel when its root is a form window, and run Cancel on Escape. Handlers set in `onBuilt` replace these.
- Added `WidgetType.Builder.content(...)`, `WidgetType.content(widget)` and `BuiltUi.contentOf(node)` for container types that keep their children in an inner panel. The UI editor uses them for drops, cell lines, snap guides and scroll positions.

## 1.0.3 for Minecraft 26.1.2

- Added multi-select to the UI editor: Ctrl+click, Shift+click, Shift+drag box selection and Ctrl+A. Moving, nudging, copying, duplicating, deleting and reordering act on the whole selection, and undo restores it.
- Added Ctrl+X to cut in the UI editor, and Cut and Select all to its menus.
- Added `TableLayout` and a `table` value for the `layout` property of UI layouts: columns and rows sized `auto`, in pixels, or by a `*` share through `columnSizes` and `rowSizes`, with extra children adding rows instead of overflowing. `JavaExporter` and the Figma plugin handle it.
- Added `CellLayout`, implemented by `GridLayout` and `TableLayout`, which reports track positions and child placements.
- Added table editing to the UI editor: Table... in the palette and Insert menu, cell lines on the canvas, click an empty cell to place a widget there, drag a widget to another cell (single cells swap), drag the right and bottom handles to change spans, and right-click for inserting, deleting and sizing rows and columns.
- Added `anchor` to the fields the UI editor shows for children of a grid. `GridLayout` already honoured it.
- Made dragging work in every layout of the UI editor: drop indicators, moving a widget into another container, dragging from the palette, dragging in the structure list, and Esc to cancel. Each drop is one undo step.
- Hid property fields in the UI editor that the widget's layout does not use.
- Added `rowDrag`, `cancelRowDrag`, `rowRect` and `scrollNearEdge` to `ListView`.
- Made the UI editor's structure list scroll when a drag is held near its top or bottom.
- Added dragging table lines to resize rows and columns in the UI editor.
- Added an Arrange menu to the UI editor with align and distribute for widgets in absolute and anchor panels.
- Added snap guides to the UI editor: moving a widget in an absolute or anchor panel, or resizing one in an absolute panel, snaps to its parent and siblings and shows a line for each match. Shift turns them off.

## 1.0.2 for Minecraft 26.1.2

- Converted the project to common, NeoForge, and Fabric modules with separate loader artifacts and publishing tasks.
- Added Fabric support for the GUI toolkit, scoped HUD editor, themes, commands, networking, and JEI integration.
- Replaced loader-specific fluid values, event subscriptions, and payload contexts in shared APIs with portable equivalents and loader adapters.
- Retained saved HUD layouts, configuration paths, and NBT editor validation across both loaders.
- Fixed Fabric client command routing so server-side NBT editor commands reached the server.

- Added mod-specific HUD editors with scoped movement, visibility, scaling, defaults, and save actions.
- Kept other mods' HUDs rendering without editor controls while a scoped editor was open.
- Added opt-in HUD keybindings using each consuming mod's controls category, display name, and translation key.
- Removed automatic registration of the global BBLib HUD key and retained the shared editor through `/bblib hud` and an optional "Edit All HUD Layouts" binding.

- Added validators that return an error message to `TextField`, `IntField` and `TextArea` through `validator(predicate, message)` and `validation(Validator)`. Validators can read other fields or any other data and are rechecked every frame.
- Showed a field's validation message above its tooltip and on the Accept tooltip of `TextOverlay`, `TextAreaOverlay` and `FormWindow`.
- Added validation to `TextArea`; `TextAreaOverlay` now refuses to accept invalid text.
- Blocked Accept, Shift+Enter and `accept()` in `FormWindow` while a visible, enabled field inside it is invalid or a form-level check (`validWhen`, `validation`) fails. The form shows the first message in the bottom bar and focuses the first invalid field on a refused accept; `validateFields(false)` turns the field check off.
- Committed dirty text fields in `FormWindow` before `onAccept` runs.
- Treated a validator that throws as invalid instead of letting the exception reach the render loop.

- Closed a `BBScreen` when its last window or layer closes, so the close box or Escape no longer leaves an empty dimmed screen behind. `closeWhenEmpty(false)` keeps the screen open.
- Limited `/bblib demo` to development environments, so players in distributed packs no longer see it.
- Added worked UI examples in `docs/ui-examples.md`, kept as compiled test sources that `ExamplesDocTest` checks against the page.

- Added `select(index, notify)` and `selectItem(item, notify)` to `ListView` and `PagedGrid`, and `onSelect` and `selectable(true)` to `PagedGrid`. The one-argument methods behave as before.
- Added `FormRows`, a labelled form layout with an auto-sized label column, section headers, full-width rows, a right-aligned button bar and rows that collapse when their control is hidden.
- Added `DecimalField` for decimal input with a range, step and decimal places; out-of-range values below the minimum show the allowed range until they snap on commit.
- Added `Binder`, which binds form widgets to model getters and setters with load, all-or-nothing apply, reset, dirty tracking, validation and ready-made Apply and Reset buttons. Added `setValue` to `Dropdown` and `CycleButton`.
- Added `DialogWindow`, a content-sized modal form with validated Accept and Cancel, and `Prompt.text` and `Prompt.choose` for one-line text input and picking from a searchable list.
- Added `ListEditor`, a list with Add, Remove, Up and Down buttons that enable themselves, add through a factory or a prompt, optionally confirm removal and keep the selection on the edited item.
- Added `SwitchPanel`, which rebuilds its content when a watched value changes, and `EditorRegistry`, which builds an editor for a value by class, interface, rule or fallback.
- Added `RegistryPicker` and `IdField` for choosing items, blocks, entities, effects, sounds and enchantments from a searchable list with icons, with unknown ids rejected.
- Added a layout inspector, toggled with `/bblib inspect` in development environments, that outlines widgets, describes the hovered one and copies a dump of its subtree with F8.
- Added `MenuBar`, a window menu strip whose menus open under their titles and switch as the mouse moves across them, and `openContextMenu(items, anchor, offsetX, offsetY)`.
- Added JSON UI layouts: `UiDocument` and `UiNode` describe a widget tree, `WidgetTypes` registers the built-in and mod widget types with their properties, `UiBuilder` builds a document with per-id overrides, `LayoutScreen` opens one, and layouts load from `assets/<namespace>/bblib/ui/` or `config/bblib/ui/`.
- Added `JavaExporter`, which turns a UI layout into Java source with one statement per widget property.
- Added an in-game UI layout editor (`/bblib ui edit [id]`, development environments only) with a widget palette, structure list, property panel, drag to move and resize, undo and redo, preview mode, and saving into the mod's sources or `config/bblib/ui/`.
- Added Figma import to the UI editor: File > Import from Figma reads a frame through the Figma REST API and turns auto layout, layer names and text into a layout (`FigmaImporter`, `FigmaClient`).
- Added a Figma plugin (`figma-plugin/`) that draws a pasted layout as Figma frames and stores each widget's JSON on its frame, so a later import from Figma keeps properties Figma cannot show.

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
