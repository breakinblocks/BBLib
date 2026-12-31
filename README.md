# BBLib

BBLib is a shared library mod for NeoForge and Fabric 26.4.1 (Java 25). It exists so that Breakin Blocks mods can stop re-implementing the same screens, overlays and helpers. It ships:

- A retained-mode GUI toolkit with themes, layouts, draggable and resizable windows, modal layers, context menus, a color picker, a multi-line text editor, HUD overlays with an in-game layout editor, and about forty ready-made widgets.
- A utility layer: an RGBA color value type with palettes, math and chunk helpers, a chat-format-code parser, custom named text colors, item and fluid keys, search term parsing, and network codec helpers.
- An NBT editor for items, block entities, entities and players, opened through `/bblib nbtedit`.
- JEI hooks so the recipe and usage keys work over any library screen, plus ghost ingredient drop targets.
- Menu helpers: typed `ContainerData` syncing, button id allocation, and a generic client-to-server menu action payload.

Version scheme is `<minecraft>-<mod>`, currently `26.4.1-1.0.15`. Loader jars are `bblib-neoforge-26.4.1-1.0.15.jar` and `bblib-fabric-26.4.1-1.0.15.jar`.

## Adding it to a mod

```gradle
repositories {
    maven { url = "https://maven.breakinblocks.com/releases" }
}
dependencies {
    // NeoForge module:
    implementation "com.breakinblocks.bblib:bblib-neoforge:26.4.1-1.0.15"
    // Fabric module (Loom):
    // implementation "com.breakinblocks.bblib:bblib-fabric:26.4.1-1.0.15"
}
```

For Fabric Loom, replace the NeoForge dependency with `implementation "com.breakinblocks.bblib:bblib-fabric:26.4.1-1.0.15"`.

Declare `bblib` as a required dependency in your loader metadata (`neoforge.mods.toml` or `fabric.mod.json`). Fabric also requires Fabric API. JEI is optional on both loaders.

## Building and running

```bash
./gradlew build                 # both loader jars in neoforge/build/libs and fabric/build/libs
./gradlew test                  # shared regression suite on both loader classpaths
./gradlew :neoforge:runClient   # NeoForge development client
./gradlew :fabric:runClient     # Fabric development client
./gradlew :neoforge:runServer   # NeoForge dedicated server
./gradlew :fabric:runServer     # Fabric dedicated server
```

Development runs use loader-specific `runs/26.4.1/client` and `runs/26.4.1/server` folders so testing this branch does not reuse another Minecraft version's worlds.

Set `recipe_viewer=jei` in `gradle.properties` to include JEI in development runs. Java 25 and the checked-in Gradle wrapper are required. The module layout, convention plugins, and service-loader adapters follow Graveless.

Shared code compiles against vanilla Minecraft through NeoForm, then compiles into each loader jar. Minecraft 26.4.1 is unobfuscated, so Fabric uses the non-remapping Loom plugin; both loader jars use the official class names. NeoForge uses the common access transformer; Fabric uses the matching access widener. Loader metadata and service registrations are in each loader's resources.

### Migrating integrations to the shared API

- Import `com.breakinblocks.bblib.fluid.FluidStack` for fluid widgets, `FluidKey`, and `MenuSync`. This immutable display value uses millibuckets on both loaders. Convert NeoForge values with `NeoForgeFluids.fromStack(stack)` / `toStack(value)`. Convert Fabric variants and droplet amounts with `FabricFluids.fromVariant(variant, droplets)` / `toVariant(value)`. Fabric amounts and capacities must be converted with `toMillibuckets`; sub-millibucket remainders are rounded down for display. These adapters are for UI values, not lossless storage transfers.
- Pass `event::register` to HUD key helpers on NeoForge, or `KeyMappingHelper::registerKeyMapping` during Fabric client initialization. The helper still registers nothing automatically.
- Subscribe with `CustomClickEvent.registerListener(event -> ...)` and `RegisterTextColorsEvent.registerListener(event -> ...)` during mod initialization. These callbacks are shared across loaders and are no longer NeoForge event-bus events. Color listeners registered after BBLib initializes are invoked immediately, so registration works regardless of mod initialization order.
- Register payloads through `NetUtil.registerC2S(type, codec, handler)` and `registerS2C(type, codec, handler)` during mod initialization. NeoForge queues registration until its payload registration event; Fabric registers immediately. Handlers receive BBLib's `PayloadContext`; use `enqueueWork` for game-state changes. Packet IDs, codecs, NBT permission checks, and editor-session validation were retained.

The public GUI layout and HUD ownership APIs remain shared. Config paths and saved HUD placements are unchanged.

## Package map

| Package | Side | Contents |
| --- | --- | --- |
| `ui.core` | client | `Widget`, `Panel`, `UiRoot`, `Layout`, `LayoutData`, `Behavior`, `EditSession`, `LayerOptions`, `CursorType`, `Validator`, `Validatable`, JEI ingredient types |
| `ui.layout` | client | `AbsoluteLayout`, `AnchorLayout`, `LinearLayout`, `GridLayout`, `TableLayout`, `FlowLayout` |
| `ui.behavior` | client | `DragBehavior`, `ResizeBehavior` |
| `ui.widget` | client | All widgets, overlays, dialogs, context menu, toasts, color picker |
| `ui.screen` | client | `BBScreen`, `BBContainerScreen`, `FormScreen`, `LayoutScreen`, `BusyScreen`, cursor applier |
| `ui.doc` | client | `UiDocument`, `UiNode`, `WidgetType`, `WidgetTypes`, `PropertySpec`, `UiBuilder`, `BuiltUi`, `UiLayouts`, `JavaExporter` |
| `ui.doc.editor` | client | `UiEditorScreen`, `EditorCanvas`, `EditorHistory`, `EditorRules`, `LayoutFiles` |
| `ui.doc.figma` | client | `FigmaImporter`, `FigmaClient` |
| `ui.hud` | client | `HudRegistry`, `HudElement`, `RowsHudElement`, `HudLayer`, `HudEditScreen` |
| `ui.color` | client | `Theme`, `Themes`, `ColorToken`, `Skin`, `ThemeLoader`, `Colors` (packed int helpers) |
| `ui.render` | client | `UiGraphics`, `Painter`, `ViewportRenderState`, `ViewportRenderer` |
| `ui.geom` | client | `Rect`, `Insets`, `Size`, `Anchor`, `Align`, `Axis` |
| `ui.anim` | client | `AnimatedFloat`, `Easing` |
| `ui.util` | client | `ClientTasks`, `TextUtil`, `Modifiers`, `UiSounds`, `MenuButtons` |
| `color` | both | `Color`, `MutableColor`, `ColorTables` |
| `math` | both | `Bits`, `MathUtil`, `XZ`, `ChunkDimPos` |
| `text` | both | `FormatParser`, `StringUtil`, `TimeUtil`, `TooltipList`, `ComponentUtil`, custom text colors |
| `item` | both (`FluidTextures` client) | `ItemKey`, `FluidKey`, `ContainerKey`, `ItemStackSet`, `ModNames`, `CraftingRemainderSetter` |
| `util` | both | `Lazy`, `OptionalBoolean`, `ChainedBooleanSupplier`, `BooleanConsumer`, `MapUtil`, `SearchTerms`, `NbtUtil` |
| `net` | both | `NetUtil`, `BBNetworking`, `UiActionPayload`, `UiActionHandler`, NBT edit payloads |
| `menu` | both | `MenuSync`, `ButtonIds` |
| `nbtedit` | screen client, handlers server | `NbtEditScreen`, `NbtEditInfo`, `NbtEditSessions`, `NbtResponseHandlers` |
| `command` | server | `/bblib nbtedit ...` |
| `integration.jei` | client | `BBJeiPlugin` |
| `client` | client | `BBLibClient`, `ClientUtil`, `CustomClickEvent`, `demo.DemoScreen` |
| `mixin` | both | Five small mixins (see below) |

## GUI toolkit

Complete, tested examples are in [docs/ui-examples.md](docs/ui-examples.md): a settings form with validation, a list and detail window with dialogs, a machine screen with synced values and actions, and a custom widget.

### Core model

| Piece | Purpose |
| --- | --- |
| `Widget` | Base class. Bounds relative to its parent, `visible`/`enabled` plus `visibleWhen`/`enabledWhen` suppliers, focus, hover with enter/exit hooks, alpha, per-widget theme override, declarative tooltips (subclasses can add lines through `resolveTooltip()`), `Behavior` list, `cursor()` shape hint, `ingredientUnderMouse()` for JEI, double-click hook, `id` lookup via `find(id)`. |
| `Panel` | Ordered children, a `Layout`, padding, scale, clipping, scroll offsets, chrome (`NONE`, `WINDOW`, `PANEL`, `INSET`), optional header text, background and foreground painter callbacks, mouse capture on press, `bringToFront`, `packToContent`, dirty-layout tracking. |
| `UiRoot` | Top of a tree. Owns the theme, the focused widget (click on nothing clears focus, Tab and Shift+Tab cycle), screen size, the layer stack, double-click detection (300 ms, same button and widget), Shift+Enter routing to `AcceptsShiftEnter` widgets, context menus, cursor resolution, ghost target collection, and the single deferred tooltip per frame. |
| `Layout` | Strategy applied to a panel's children. Constraints sit on the child through `LayoutData` (anchor, offset, relative position and size, fixed size, weight, fill, cross alignment, margin, grid cell and span, line break). |
| `Behavior` | Composable input handler attached to any widget: tick, mouse, key, double click, paint overlay. |
| `UiGraphics` | Wrapper over `GuiGraphicsExtractor` with a translate/scale stack, alpha stack, theme stack, local-to-screen scissor conversion, fills, gradients, outlines, bevels, sprites, atlas sprites (fluids), items, entity and picture-in-picture submission, text helpers (fit with ellipsis, wrap, header text) and tooltip requests. |
| `Painter` | Theme-aware primitives: window, panel, panel header, inset, slot, button with `ButtonState`, scrollbar, title bar, checkbox, text field, progress, stat bar, scrim, focus ring, hover and selection tints, resize grip, separator, vanilla chest background. |

Coordinates are always local: a widget paints from `(0,0)` to `(width,height)` and receives mouse events in that space. Panels translate for their children, so nesting, scrolling and scaled panels work without any widget knowing where it sits on screen.

The default `AbsoluteLayout` leaves a child's own bounds alone unless the child was added with explicit `LayoutData` (fill, anchor, relative size), in which case it is placed like `AnchorLayout` would. A dragged window therefore keeps its position while the tab panel inside it fills the content area.

Layouts:

- `AnchorLayout`: anchor plus pixel offset, or relative position and size, per child.
- `LinearLayout`: vertical or horizontal, gap, weights sharing leftover space, cross alignment and fill.
- `GridLayout`: fixed cell size or equal split, optional explicit cell and span, `GridLayout.slots(cols)` for 18 px inventory grids.
- `TableLayout`: rows and columns with their own sizes, for forms and control panels. Each size is `auto` (fits the largest child), a number (fixed pixels), or `*` or `2*` (a share of the spare space). Missing sizes are `auto`, and children past the last row add `auto` rows instead of overflowing. Children use the same explicit cell and span as `GridLayout`, plus `anchor`, `fill` and `margin` inside the cell.

```java
Panel form = new Panel().layout(TableLayout.create(2, 2).columnSizes("auto, *").gap(4, 4));
form.add(new Label(Component.literal("Name")), LayoutData.cell(0, 0).anchor(Anchor.CENTER_LEFT));
form.add(new TextField(), LayoutData.cell(1, 0).fill(true));
```

- `FlowLayout`: wrapping rows with line alignment.

### Screens

`BBScreen` owns one `UiRoot` sized to the screen. Subclasses implement `build(UiRoot)`, which runs on every `init()` (including resize). It remembers the screen that was open before it (never the chat screen, and it looks through a `BusyScreen`), restores that screen and the raw cursor position on close, and offers `openIfNotCurrent()`, `openLater()`, `openAfter(Runnable)`, `returnToParent(boolean)`, `setParent(Screen)`. Escape and mouse button 3 go to the root first (a layer or context menu pops, a focused text field just loses focus) and then to `onEscape()`, which closes by default. Once the screen has had content, it closes itself when the last root child and the last layer are gone, so closing its only window with the close box, Escape or `close()` returns to the parent instead of leaving an empty dimmed screen. `pauses`, `dimBackground`, `blurBackground` and `closeWhenEmpty` (on by default) are fluent options.

`BBContainerScreen<T>` does the same for `AbstractContainerScreen`. Its root covers the menu image rect; vanilla draws slots between the root's background pass and the layer and tooltip pass, so chrome sits under items while popups and tooltips sit above them. `installWindowBackground()` paints the themed window and title strip, `sendButton(id)` sends a vanilla menu button click.

`FormScreen` hosts a `FormWindow`: a top region (title, optional close button, optional search box), a scrolling main region and a bottom region with Accept and Cancel. Shift+Enter accepts, Escape runs the cancel path. Accept stays disabled while any field in the form is invalid or a form-level check fails (see [Validation](#validation)). `formBounds()` chooses the window size (75% by 90% of the screen by default).

`BusyScreen` is an optional busy overlay with thread-safe status lines and an indeterminate bar; `finish()` closes it from any thread.

```java
public class MyScreen extends BBScreen {
    public MyScreen(Screen parent) {
        super(Component.literal("My Screen"), parent);
    }

    @Override
    protected void build(UiRoot root) {
        Window window = new Window(getTitle()).resizable(200, 120, 500, 400);
        window.setBounds(new Rect(0, 0, 260, 180));
        window.layout(LinearLayout.vertical(4));
        window.add(new Label(Component.literal("Hello")).title());
        window.add(new Button(Component.literal("Close"), window::close).size(60, 14));
        openCentered(window);
    }
}
```

```java
public class GrinderScreen extends BBContainerScreen<GrinderMenu> {
    public GrinderScreen(GrinderMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 200, 220);
    }

    @Override
    protected void build(UiRoot root) {
        installWindowBackground();
        root.add(new SlotDecor(20, 139, 9, 3));
        root.add(new SlotDecor(20, 197, 9, 1));
        Panel process = new Panel(new Rect(8, 18, 112, 50)).chrome(Panel.Chrome.PANEL).header(Component.literal("Process"));
        process.add(new ProgressBar(new Rect(42, 26, 28, 9), menu::progress));
        process.add(new FluidGauge(new Rect(80, 14, 16, 32), menu::lubricant, 8000));
        root.add(process);
        root.add(new Graph(new Rect(118, 84, 68, 32), menu::power));
        root.add(new Button(Component.literal("Mode"), () -> sendButton(GrinderMenu.MODE_BUTTON)).bounds(8, 100, 50, 14));
    }
}
```

### Layers, dialogs and menus

- `root.pushLayer(widget)` opens a modal layer with scrim that closes on outside click and Escape; `pushLayer(widget, LayerOptions)` controls each flag and can attach an `EditSession`.
- `pushLayerAt(widget, anchor, dx, dy, options)` and `pushLayerAtMouse(widget, options)` place a layer next to a widget or at the mouse and keep it at least 10 px inside the screen.
- `EditSession` delivers one accept-or-cancel result exactly once; a layer that closes by any other route cancels its session.
- `Confirm.ask(root, title, description, answer)` is an in-screen yes/no dialog (Enter or Y, Escape or N).
- `DialogWindow` is a small modal form: a title, any content added to `main()` (a `FormRows` works well), and Accept and Cancel buttons. `open(root)` sizes it to its content (`width(int)` sets the width, 220 by default), centers it and pushes a modal layer that ignores outside clicks. Accept follows the same validation as `FormWindow`, Escape and Cancel run `onCancel`, and each dialog finishes exactly once. Rename the buttons through `acceptButton().label(...)`.
- `Prompt.text(root, title, label, initial, validator, onAccept)` asks for one line of text; Enter accepts while the text is valid. `Prompt.choose(root, title, options, labeler, initial, onAccept)` picks one item from a list, adds a search box past eight options, accepts on double click and keeps Accept disabled until something is selected.
- `RegistryPicker.open(root, title, entries, initial, onPick)` picks a registry id from a searchable list with icons, names and ids. The search box takes the same terms as JEI: plain words match names and id paths, `@mod` filters by namespace, `#tag` by item tag. Entries come from `RegistryPicker.items()`, `blocks()`, `entities()` (with spawn egg icons), `effects()`, `sounds()`, `enchantments()` (read from the current world), or `entries(registry, name, icon)` for any other registry.
- `IdField` is a text field with a browse button that opens that picker: `IdField.items()`, `blocks()`, `entities()`, `effects()`, `sounds()` and `enchantments()`. It accepts short ids such as `diamond` and turns red with "Unknown id" for anything not in the registry. `required(true)` rejects an empty value and `validation(...)` adds your own rule. Bind it with `binder.text(idField.field(), getter, setter)`; `parsedId()` returns the parsed `Identifier`.
- `root.openContextMenu(items)` and `openContextMenu(items, anchor)` show a `ContextMenu` built from `MenuItem` entries: titles, separators, actions with sprite or item icons, disabled rows, rows that ask for confirmation, rows that keep the menu open, and sub-menus. Menus split into columns when taller than the screen.
- `MenuBar` is a desktop-style menu strip for the top of a window: `new MenuBar().menu("File", () -> List.of(...)).menu("View", ...)`. Each menu's items come from a supplier, so labels and enabled states are current every time it opens. Clicking a title opens its menu under it, clicking it again closes it, and moving the mouse to another title while a menu is open switches to that menu. Add it above the window content, for example `window.layout(LinearLayout.vertical(0).fillCross(true))` then `window.add(bar, LayoutData.create().height(MenuBar.DEFAULT_HEIGHT))`. `openContextMenu(items, anchor, offsetX, offsetY)` opens any context menu at an offset from a widget.
- `Toasts.info` and `Toasts.error` add themed toasts to the vanilla toast system.
- `TextOverlay` (single line with Accept and Cancel) and `TextAreaOverlay` (multi line, Shift+Enter accepts) are the standard editing popups. Both disable Accept while their field is invalid and show the validation message on its tooltip.

### Widgets

Controls: `Button` (label, sprite, item or fluid icon, left and right press, `selectedWhen`, flat mode, hand cursor), `ToggleButton`, `CycleButton<T>`, `ConfirmButton` (two stage with timeout), `MultiStateButton`, `Checkbox` (radio variant, `RadioGroup`), `Slider`, `NumberStepper` (base/shift/ctrl steps or a custom `StepFunction`), `SegmentedControl<T>`, `Dropdown<T>`, `TabPanel`.

Text: `TextField` (filter, validator with error message and invalid color, hint, max length, dirty tracking, `seed()` that refuses to clobber typing, wheel value hook, commit on Enter and focus loss, Escape clears focus, I-beam cursor), `IntField` (bounded, snaps out-of-range text, wheel steps), `DecimalField` (decimal input with range, step, fixed or trimmed decimal places, wheel steps; typing past the maximum snaps at once, a value below the minimum turns red with the allowed range and snaps on Enter, commit or focus loss), `SearchBox`, `TextArea` (vanilla `MultilineTextField` model, validator, click and drag selection, double-click word selection, keeps its caret visible inside a `ScrollPanel`), `Label`, `TextBlock` (wrapped).

Display: `KeyValueRows`, `ProgressBar` (procedural or textured, both axes, blocked overlay), `StatBar`, `FluidGauge`, `Graph` (ring buffer, auto scaled), `ItemView`, `Image`, `Separator`, `Spacer`, `SlotDecor`, `SlotOverlay` (tint locked slots), `HoverArea`.

Containers: `Panel`, `ScrollPanel` (one axis, `reserveBarSpace` policy, `reveal(rect)`), `FilteredListPanel` (substring filter over child labels with `visibleCount()`), `CollapsibleGroups` (grouped rows with headers, expand and collapse all, `+`/`=`/`-` hotkeys, collapse state kept across rebuilds), `ListView<T>` (virtualised rows, filter, selection, row tooltips, double click, keyboard), `PagedGrid<T>` (row-scrolling grid with selection, double click, fluid cell renderer, JEI ingredient lookup), `Window` (title bar, close, collapse, drag, resize), `FormWindow`, `FormRows` (labelled form layout, see below).

Selection in `ListView` and `PagedGrid` follows one rule: `select(index)` calls `onSelect` and `selectItem(item)` does not. Both take a `notify` flag when you need the other behavior, for example `selectItem(added, true)` after adding an item. `PagedGrid` selects on left click once `selectable(true)` is set.

`ListEditor<T>` wraps a `ListView` over a mutable list with Add, Remove, Up and Down buttons that enable themselves. `adder(supplier)` adds an item at once and `addPrompt(done -> ...)` adds whatever the callback receives, which suits a `Prompt` dialog. A new item is appended and selected with `onSelect` called; removing selects the neighbour; moving keeps the item selected. `confirmRemove(item -> question)` asks before removing, `onEdit` runs on double click, `onChange` after every edit, and `reorderable(false)` hides the arrows. `addItem`, `removeItem` and `moveSelected` do the same from code.

`SwitchPanel<T>` shows a widget built for the current value of a supplier and rebuilds it only when that value changes (by identity, or `sameWhen(equals)`), so a master and detail screen is one line: `new SwitchPanel<>(list::selectedItem, editors::create)`. It shows `emptyText` while the value is null or no editor exists, and `refresh()` forces a rebuild. `EditorRegistry<T>` (in `ui.form`) builds that editor: `register(Type.class, factory)` matches the most specific class, then interfaces; `when(predicate, factory)` rules are checked first and suit enum-typed data; `fallback(factory)` covers the rest.

3D: `EntityView` (mouse follow, auto spin, or orbit drag) and `Viewport3D` (orbit and zoom; `Viewport3D.ofBlock` renders a block state). Both go through the 26.4.1 picture-in-picture pipeline: `EntityView` builds an `EntityRenderState`, `Viewport3D` submits a `ViewportRenderState` handled by `ViewportRenderer`, which the mod registers on `RegisterPictureInPictureRenderersEvent`.

Color: `ColorPicker` (hue/saturation disc, brightness bar, optional alpha bar with checkerboard, hex field, palette menu, 16 swatches, recent colors, live preview, Shift+Enter accepts and Escape restores the original) with `Palette` presets for chat colors, dye colors, Nord, reds, greens and blues.

Every value-driven widget reads live state through suppliers; most offer `bind(supplier, consumer)` for two-way use.

### Form rows

`FormRows` lays out a labelled form without hand-built row panels: a label column sized to the widest label, controls that fill the rest of the width, section headers, full-width rows and a right-aligned button bar.

```java
FormRows form = new FormRows()
        .section("Profile")
        .row("Name", nameField)
        .row("Limit", limitField)
        .section("Behavior")
        .row("Mode", modeDropdown)
        .row("Notes", notesArea, 40)
        .full(new Label(Component.literal("Changes apply on save")).dim())
        .buttons(resetButton, applyButton);
scroll.add(form, LayoutData.filled());
```

Rows are `rowHeight` tall (14 by default) unless the control is taller, a height is passed to `row`, or the control has a fixed height in its `LayoutData`; a fixed width there keeps the control narrower than the column. A row whose control is hidden, for example through `visibleWhen`, hides its label and gives up its space, which suits fields that only apply to some modes. `gap`, `labelGap`, `sectionGap`, `rowHeight` and `labelWidth` (a fixed label column) tune the spacing. `entries()` lists the rows in order and `labelOf(control)` returns a row's label; removing a control removes its label too.

### Binding a form to data

`Binder` (in `ui.form`) connects widgets to the data they edit, so an editor needs no hand-written "copy into the controls" and "copy back" methods. Each widget holds the edited value; the model only changes on `apply()`.

```java
Binder binder = new Binder()
        .text(nameField, () -> action.getName(), action::setName)
        .integer(limitField, action::getLimit, action::setLimit)
        .decimal(ratioField, action::getRatio, action::setRatio)
        .checkbox(enabledBox, action::isEnabled, action::setEnabled)
        .dropdown(modeDropdown, action::getMode, action::setMode)
        .load();
form.buttons(binder.resetButton(), binder.applyButton());
```

| Call | Behavior |
| --- | --- |
| `load()` | Copies the model into the widgets and marks them clean. Call it once after binding and again when the model changes underneath. |
| `apply()` | Writes every widget back to the model, all or nothing: it returns `false` and writes nothing while a bound field is invalid or a binder rule fails. |
| `reset()` | Reloads the model values, throwing away edits. |
| `isDirty()`, `isDirty(widget)` | Whether anything, or one widget, differs from what was loaded. |
| `isValid()`, `validationError()` | Validation across the bound widgets (visible and enabled only) plus `validWhen(condition, message)` or `validation(supplier)`. |
| `applyButton()`, `resetButton()` | Ready-made buttons: Apply is enabled while there are valid edits and shows the error on its tooltip, Reset while there are edits. |

Typed helpers cover `TextField`, `TextArea`, `IntField`, `DecimalField`, `Checkbox`, `ToggleButton`, `Dropdown`, `CycleButton` and `Slider`; `bind(widget, read, write, getter, setter)` handles any other widget, including your own. Leave bound widgets unbound in the widget sense (no `bind(...)` or change callbacks writing to the model), because the binder decides when the model changes. `onApply` and `onReset` run after each. `Dropdown.setValue` and `CycleButton.setValue` set a value without firing their callbacks.

### Validation

`TextField`, `IntField` and `TextArea` take a validator. A validator is an ordinary function, so it can read anything in scope: another field, menu state, a list the server sent. It runs again every frame the field paints, so a field that depends on another one turns red, or back, as soon as the other value changes.

| Call | Behavior |
| --- | --- |
| `validator(predicate)` | Pass or fail with no message. `validator(null)` removes the validator. |
| `validator(predicate, message)` | Fails with a fixed `Component` message. |
| `validation(Validator<String>)` | Returns `null` when the value is valid, or a `Component` saying what is wrong. Use it when the message depends on the value or on other data. |

Each call replaces the previous validator. `Validator.of(test)`, `Validator.of(test, message)` and `Validator.of(test, () -> message)` build one from a predicate, and `first.and(second)` chains two and reports the first failure. A validator that throws counts as invalid rather than crashing the screen; the exception is logged at debug level.

An invalid field draws its text in the theme's `NEGATIVE` color and puts its message, in red, above its normal tooltip. Both `TextField` and `TextArea` keep invalid edits dirty and skip `onCommit`. For multiline input, use `area.responder(...)` for each value change or `area.onCommit(...)` to receive valid edits on focus loss or form submission. Enter inserts a newline. Use `area.commitOnFocusLoss(false)` to defer commits until submission or an explicit commit.

`FormWindow` checks the fields inside it. Accept is disabled while any visible, enabled `Validatable` in the window fails, and Shift+Enter and `accept()` follow the same rule. Fields that are hidden or disabled, or sit in a hidden or disabled panel, are skipped. A refused accept focuses the first invalid field and scrolls it into view. The first message, preferring one that has text, is shown at the left of the bottom bar and on the Accept tooltip. Before `onAccept` runs, the form commits every dirty text field, so their `onCommit` handlers have already run when it fires.

Put a rule on the field it belongs to, so the message appears on that field and a refused accept focuses it. Use a form-level check for a rule that belongs to no single field:

```java
TextField name = new TextField().validator(s -> !s.isBlank(), Component.literal("Enter a name"));
IntField min = new IntField().range(0, 64);
IntField max = new IntField().range(0, 64);
max.validation(s -> max.intValue() >= min.intValue() ? null : Component.literal("Max must be at least Min"));

form.main().add(name);
form.main().add(min);
form.main().add(max);
form.validation(() -> takenNames.contains(name.value()) ? Component.literal("That name is taken") : null);
```

| `FormWindow` call | Behavior |
| --- | --- |
| `validWhen(condition)` | Form-level check with no message. `validWhen(null)` removes it. |
| `validWhen(condition, message)` | Form-level check with a fixed message. |
| `validation(supplier)` | Form-level check that returns `null` or a message. |
| `validateFields(false)` | Stops checking fields; only the form-level check gates Accept. |
| `showValidationMessage(false)` | Hides the message in the bottom bar. The Accept tooltip still shows it. |
| `isValid()`, `validationError()`, `invalidFields()` | Current state, for custom buttons or indicators. |

The three form-level calls replace each other. A custom widget takes part in form validation by implementing `Validatable` (`validationError()` returning `null` when valid); the form does not look inside a `Validatable`, so a composite widget reports for its own children.

### Behaviors

```java
panel.behavior(DragBehavior.create().handle(w -> new Rect(0, 0, w.width(), 12)).snap(4));
panel.behavior(ResizeBehavior.create().min(80, 60).max(400, 300));
```

Both clamp to the parent, raise the widget on grab, and call back on start, drag and end. Any widget can add its own `Behavior` implementation.

### Themes

Every color comes from a `ColorToken` looked up on the active `Theme`. Themes also carry integer metrics (border, header height, title bar height, padding, gap, row height, button height, scrollbar width, slot size), flags (text shadow, uppercase headers), an opacity, a style (`FLAT`, `BEVEL`, `SOFT`, `BRUTAL` or `GLASS`, see below), and an optional `Skin` that maps chrome keys to nine-slice sprites. Built-in themes: `bblib:dark` (default), `midnight`, `blood`, `vanilla`.

```java
Theme mine = Themes.DARK.derive(MyMod.id("mine"))
        .color(ColorToken.ACCENT, 0xFFE0B458)
        .color(ColorToken.HEADER_BG, 0xFF3A2A10)
        .build();
Themes.register(mine);
```

Use a theme per root (`new UiRoot(theme)` or the `BBScreen` constructor), per widget (`widget.theme(theme)`), or globally with `/bblib theme <id>`.

Resource packs add or override themes at `assets/<namespace>/bblib/themes/<name>.json`:

```json
{
  "parent": "bblib:dark",
  "style": "flat",
  "opacity": 0.95,
  "colors": { "accent": "#FF35F1D7", "window_bg": "#F016191C" },
  "metrics": { "header_height": 11, "uppercase_headers": true },
  "skin": { "button": "minecraft:widget/button" }
}
```

Players can override any theme in `config/bblib/themes.json` (`default`, `opacity`, `reduce_motion`, `motion_speed`, and an `overrides` map keyed by theme id).

#### Styles and surfaces

A theme's `style` picks a set of surface recipes: `flat`, `bevel`, `soft` (pixel-rounded corners and soft shadows), `brutal` (chamfered corners, thick borders, hard offset shadows) or `glass` (translucent fills with light borders). A surface is a named kind such as `window`, `card`, `popover`, `button`, `field`, `badge` or `switch_track` (`SurfaceKind` lists them all), and its recipe sets the fill, border, corners, shadow, focus ring, text color and per-state changes. `Painter.surface(g, rect, kind, flags)` draws any of them, and the existing `Painter` calls go through the same recipes.

Recipes merge in this order: the style's preset, the parent kind for dotted names (`button.primary` starts from `button`), then the theme's own `surfaces` block. Values can name a token, a hex color, `none`, or a token with a modifier: `primary/50` (50% alpha), `primary+20` (20% lighter), `primary-20` (darker).

```json
{
  "parent": "bblib:dark",
  "style": "soft",
  "corners": "smooth",
  "metrics": { "radius": 4, "motion": 150 },
  "surfaces": {
    "card": { "radius": "lg", "shadow": "md", "border": "border" },
    "button.primary": { "fill": "primary", "text": "primary_fg", "hover": { "fill": "primary+10" } },
    "window": { "pattern": { "type": "texture", "texture": "minecraft:textures/block/oak_planks.png", "size": 16, "tint": "#30FFFFFF" } }
  }
}
```

Corner modes are `square`, `chamfer` (one cut pixel), `pixel` (stepped pixel-art rounding) and `smooth` (anti-aliased at the real screen resolution). Radius tokens are `none`, `xs`, `sm`, `md`, `lg`, `xl` and `full`. Shadows are `hard`, `hard_2`, `hard_3`, `drop`, `sm`, `md`, `lg`, `glow` or an object with `x`, `y`, `blur`, `spread` and `color`. Fills can be a color, a `gradient`, a `dither` (pixel-art banding between two colors) or a tiled `texture`. `glint: true` adds the enchantment shimmer. A theme `font` swaps every text draw to another font, for example `minecraft:uniform`.

`"seed"` builds a whole palette from a few colors: `{"background": "#18181B", "foreground": "#F4F4F5", "primary": "#2DD4BF", "style": "soft", "radius": 3}`. `ThemeSeed` does the same from code.

Built-in themes besides the original four: `bblib:soft`, `soft_light`, `soft_hd` (smooth corners), `brutal`, `glass` (blurs the world behind), `parchment` (dithered window fill), `deepslate`, `oak` and `obsidian` (block textures under the chrome, glint on primary buttons in obsidian).

A widget can change the theme for itself and everything inside it: `panel.themeStyle(Theme.Style.BRUTAL)`, `panel.token(ColorToken.PRIMARY, 0xFFE8336B)` or `panel.themeOverride(theme -> ...)`.

`/bblib playground` opens the theme playground: pick a base theme, change the style, corners, radius, motion and any color, see every component update live, then copy the JSON or save it to `config/bblib/themes.json` as the default.

#### Variants, sizes and motion

`Button` takes a variant (`primary()`, `secondary()`, `outline()`, `ghost()`, `destructive()`, `link()`) and a `controlSize(ControlSize.SM | MD | LG | ICON)`. `TabPanel.underline()` and `pill()` switch the tab style, and the underline slides between tabs. `Label.textSize(TextSize.XS ... XL)` scales text. Panels accept the `card` and `popover` chromes, or `chromeSurface(kind)` for any surface. The UI editor and `JavaExporter` know all of these.

Hover colors fade, checkboxes and switches animate, windows and dialogs fade and scale in. Every animation goes through `Motion`, which follows the theme's `motion` metric (milliseconds) and turns off when `reduce_motion` is set in the config.

### HUD elements

```java
HudRegistry.register(MyMod.id("machine_info"),
        new RowsHudElement<>(110, 2, RowsHudElement.lookedAtBlockEntity(MachineBlockEntity.class))
                .row(machine -> Component.literal("Tier " + machine.getTier()))
                .row(machine -> Component.literal(machine.getEnergy() + " / " + machine.getCapacity())),
        HudRegistry.Placement.at(0.01f, 0.30f));
```

Any `HudElement` (a `Panel` with a `shouldRender` gate) can be registered with a default placement: an anchor, a fractional screen position, a pixel offset, a scale and an enabled flag. Placements are saved to `config/bblib/hud.json`. The identifier's namespace identifies the owning mod, so register your HUDs using your own mod ID.

Open your mod's editor from an existing settings button or your own key handler:

```java
HudEditScreen.openFor(MyMod.MOD_ID); // Uses the installed mod's display name.
// Or supply a translated display name explicitly:
HudEditScreen.openFor(MyMod.MOD_ID, Component.translatable("gui.examplemod.name"));
```

The scoped editor allows dragging, toggling, and scaling only that mod's HUDs. Defaults and Save affect that scope; Cancel discards its staged edits. Other mods' HUDs keep rendering normally without editor controls. `new HudEditScreen(parent, modId, displayName)` supports screens that need an explicit parent.

BBLib registers no HUD controls by default. For an optional binding managed by the library, call this from your client `RegisterKeyMappingsEvent` listener:

```java
event.registerCategory(MY_CATEGORY); // Register your category once.
KeyMapping editHud = HudKeyBindings.register(event::register, MyMod.MOD_ID,
        Component.translatable("gui.examplemod.name"), MY_CATEGORY,
        "key.examplemod.edit_hud");
```

On Fabric, create your category once with `KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MyMod.MOD_ID, "controls"))`, then pass `KeyMappingHelper::registerKeyMapping` in place of `event::register` from your `ClientModInitializer`. For the optional global binding, use `HudKeyBindings.registerGlobal(category -> KeyMapping.Category.register(category.id()), KeyMappingHelper::registerKeyMapping)`.

Supply your own unique translation key (for example, `"key.examplemod.edit_hud": "Edit HUD Layout"`) and translate your category (for example, `"key.category.examplemod.controls": "Example Mod"`) in your mod's language files. On 26.4.1, pass a `KeyMapping.Category` object and register it once with the loader. The helper registers one initially unbound key per mod and handles opening the scoped editor; duplicate mod IDs or helper translation keys are rejected. Keep this registration on the client side.

`/bblib hud` and `HudEditScreen.open()` still open the shared editor for all HUDs. Integrations can opt in to its initially unbound key with `HudKeyBindings.registerGlobal(event::registerCategory, event::register)`, displayed as **HUD Customization → Edit All HUD Layouts**. This retains the original global binding identifier for existing saved assignments when registered. Existing integrations that relied on automatic registration should add their own entry point or explicitly opt in; saved HUD placements require no migration.

### UI layouts

A screen can be described as a JSON layout instead of code. Layouts are stored at `assets/<namespace>/bblib/ui/<path>.json` (resource packs can replace them), and a file at `config/bblib/ui/<namespace>/<path>.json` overrides the resource copy.

```json
{
  "format": 1,
  "name": "Machine settings",
  "width": 240,
  "height": 160,
  "root": {
    "type": "window", "id": "root",
    "props": { "title": "Machine settings", "layout": "vertical", "gap": 4, "padding": 4 },
    "children": [
      { "type": "form", "layout": { "fill": true },
        "children": [
          { "type": "section", "props": { "text": "General" } },
          { "type": "textfield", "id": "label", "props": { "hint": "Grinder" }, "layout": { "label": "Label" } },
          { "type": "intfield", "id": "radius", "props": { "min": 1, "max": 32 }, "layout": { "label": "Radius" } }
        ] },
      { "type": "button", "id": "save", "props": { "label": "$gui.done" }, "layout": { "height": 14 } }
    ]
  }
}
```

Each node has a `type`, an optional `id`, `props` for the widget, `layout` for how its parent places it, and `children` for containers. Text starting with `$` is a translation key.

| Type | Properties |
| --- | --- |
| `panel`, `scroll`, `window` | `layout` (`absolute`, `anchor`, `vertical`, `horizontal`, `grid`, `table`, `flow`), `gap`, `columns`, `rows`, `columnSizes` and `rowSizes` (tables only, such as `"auto, *, 40"`), `cellWidth`, `cellHeight`, `mainAlign`, `crossAlign`, `fillCross`, `padding`, `chrome`, `header`; windows add `title`, `closable`, `collapsible`, `draggable`, `resizable` |
| `formwindow` | a `FormWindow` with its title bar and Accept and Cancel bar: `title`, `closeButton`, `searchBox`, `bottomBar`, `acceptText`, `cancelText`, plus the panel `layout` fields and `padding`, which apply to the scrolling `main()` area that holds the children |
| `tabs` | children are pages; each child's `layout.tab` is its title |
| `form` | a `FormRows`: `gap`, `rowHeight`, `labelWidth`; a child's `layout.label` makes it a labelled row, `section` children become headers, anything else is a full-width row |
| `label`, `text`, `section` | `text`, `color` (`#RRGGBB` or `#AARRGGBB`), `style` (`normal`, `dim`, `title`, `header`), `align`, `shadow` |
| `button` | `label`, `icon` (sprite id), `item`, `flat`, `textAlign` |
| `textfield`, `textarea` | `value`, `maxLength`, `hint` or `placeholder`, `editable` |
| `intfield`, `decimalfield` | `min`, `max`, `step`, `value`; decimals add `places` |
| `checkbox`, `slider`, `cycle`, `dropdown` | `label`, `checked`; `min`, `max`, `step`, `value`; `options` (a list) and `value` |
| `idfield` | `registry` (`items`, `blocks`, `entities`, `effects`, `sounds`, `enchantments`), `value`, `required` |
| `separator`, `spacer`, `image`, `item`, `progress` | `axis`; size from `w` and `h`; `sprite`, `tint`; `item`, `slotBackground`; `value`, `vertical` |

Every node also takes `x`, `y`, `w`, `h`, `visible`, `enabled` and `tooltip`, and its `layout` takes the `LayoutData` fields: `anchor`, `offsetX`, `offsetY`, `weight`, `fill`, `width`, `height`, `margin` (`"4"`, `"4,2"` or `"l,t,r,b"`), `crossAlign`, `column`, `row`, `columnSpan`, `rowSpan`, `lineBreak`. A node without layout keys keeps its own `x` and `y` in an absolute panel.

Open a layout with a `LayoutScreen` and add behavior by widget id:

```java
public class SettingsScreen extends LayoutScreen {
    public SettingsScreen(Screen parent) {
        super(MyMod.id("settings"), Component.literal("Settings"), parent);
    }

    @Override
    protected UiBuilder configure(UiBuilder builder) {
        return builder.override("progress", node -> new ProgressBar(machine::progress));
    }

    @Override
    protected void onBuilt(BuiltUi ui) {
        ui.get("save", Button.class).onPress(this::save);
        new Binder().text(ui.get("label", TextField.class), settings::label, settings::setLabel).load();
    }
}
```

When the root of the layout is a `formwindow`, Accept and Cancel close the screen and Escape runs Cancel. Set your own handlers in `onBuilt`, for example `ui.get("root", FormWindow.class).onAccept(this::save)`, and call `close()` from them when the screen should close.

`UiLayouts.get(id)` returns a copy of a document and `UiLayouts.build(document)` or `UiLayouts.builder(document)` builds it anywhere, not only in a screen. `BuiltUi` finds widgets by id (`get(id, Type.class)` or `find(id)`) and maps between nodes and widgets. `override(id, factory)` swaps in a widget the layout cannot describe, such as one reading live data; it still takes the node's position and layout. Mods add their own widget types with `WidgetTypes.register(WidgetType.builder("mymod:gauge", Gauge.class, node -> new Gauge()).prop(...).build())`. A container type whose children go in an inner panel names it with `.content(MyWidget::body)`; the builder adds children there, `BuiltUi.contentOf(node)` returns it, and the editor uses it for drops, cell lines and guides. In a development environment `/bblib ui list` lists the known layouts and `/bblib ui open <id>` opens one.

`JavaExporter.export(document)` turns a layout into Java source: the imports it needs and a `buildName()` method that creates each widget as its own variable with one statement per property, then adds it to its parent. Use it to move a screen from JSON into code once the design settles. Mod widget types get an export with `JavaExporter.register("mymod:gauge", template)`; without one they export as a placeholder label.

### UI editor

In a development environment `/bblib ui edit` opens an editor for UI layouts, and `/bblib ui edit <id>` opens an existing one. The palette on the left adds a widget to the selected container (or next to the selected widget), the structure list shows the tree, and the property panel edits the selected widget's properties, its common fields and the layout fields its parent uses. A property set back to its default is removed from the JSON.

On the canvas a click selects, dragging moves widgets, and the handles resize (in other layouts resizing sets the layout `width` and `height`). Moves snap to 4 pixels unless Shift is held, arrow keys nudge, dragging the root or the middle mouse button pans, and Ctrl+scroll zooms. Right-click opens a menu to add children, duplicate, delete, reorder or wrap a widget in a panel. `P` switches to preview mode, where the widgets take input.

Dragging works in every layout, and a label beside the cursor shows what is moving:

- In a vertical, horizontal, flow or form panel a line shows where the widget will go, and the drop reorders it. A tab panel adds it as the last tab. In an absolute or anchor panel the widget follows the cursor.
- Drag onto another container to move the widget into it. The target is the deepest container under the cursor, outlined while you drag. The widget loses the layout fields the new parent does not use and gets that parent's defaults, including `fill` and `anchor`.
- Drag a palette row to the canvas to add a widget at that spot. Clicking a row still adds it next to the selection.
- Drag rows in the structure list. The top or bottom of a row drops before or after it, and the middle of a container's row drops inside. Palette rows and widgets from the canvas can be dropped here too.
- Each drop is one undo step, and Esc during a drag cancels it. Other keys are ignored until the mouse button is released. Holding a drag near the top or bottom of the structure list scrolls it.

In absolute and anchor panels, moving a widget snaps its edges and center to the parent and to its siblings, and a green line shows each match. Resizing in an absolute panel does the same for the edge being dragged. Where nothing matches, moves snap to the 4 pixel grid. Holding Shift turns off both.

The Arrange menu, also in the right-click menu, works on widgets in an absolute or anchor panel. Align moves a group to the edges or center of its bounding box, and one widget to those of its parent. Distribute needs three or more widgets: it keeps the first and last in place and evens the gaps between them. Each action is one undo step. Other layouts position their children themselves, so Arrange is greyed out there.

The property panel shows only the fields a widget's layout uses: `columns` and `rows` for grids and tables, `columnSizes` and `rowSizes` for tables, `cellWidth` and `cellHeight` for grids, the align fields for vertical and horizontal panels, `gap` where it applies, and `x` and `y` under absolute parents. Hiding a field does not remove its stored value.

Ctrl+click toggles a widget in the selection and Shift+click adds one, on the canvas and in the structure list. Shift+dragging from an empty part of a container selects the children the box touches. Moving, nudging, copying, cutting, duplicating, deleting and reordering all act on the whole selection; resizing and wrapping work on one widget at a time.

Form window in the palette's Containers adds a `FormWindow`. Its children go in the scrolling area between the title and the Accept and Cancel bar, and its `layout`, `gap` and `padding` apply to that area. Right-click a window, or use the Edit menu, and pick Convert to form window to turn an existing window into one, or Convert to window to go back. Conversion keeps the title, layout and children and drops the properties the other type does not have, such as `resizable` or `acceptText`. It is one undo step.

Table... in the palette and the Insert menu asks for a column and row count and adds a table. Two columns start as `auto, *`, which suits a label and a field, and other counts start with equal columns. The canvas draws cell lines on the selected or hovered table or grid:

- Click an empty cell, then pick a widget from the palette or paste, to place it in that cell. Extra pasted widgets take the next free cells, and the table adds rows if it runs out.
- Drag a widget to another cell to move it. Two single-cell widgets swap. A red cell means the widget does not fit there. A widget or group dragged in from elsewhere takes the highlighted cell, the next free one if that is occupied, and the table adds rows if it runs out.
- The right and bottom handles change `columnSpan` and `rowSpan`, stopping at the table's edge or at another widget. Widen a widget and it also gets `fill`.
- Alt+drag the same handles to size the widget inside its cell instead. That writes `width` and `height` and turns `fill` off. Exact pixel sizes are also in the property panel.
- F, or Fill cell in the Edit menu and the right-click menu, makes the selected widgets fill their cells, and pressing it again puts them back at their natural size. Filling clears any `width` and `height`.
- The `anchor` field of a cell's widget is a 3 by 3 picker for where it sits in the cell. Picking a spot turns `fill` off, and the picker is dimmed while the widget fills its cell.
- In a table, drag a line between rows or columns to resize them, and Shift turns off the 4 pixel snapping. A `*` track next to a line keeps filling the space: between two `*` tracks the line moves their shares, and otherwise the track that is not `*` gets a fixed size. Lines hidden behind a widget that spans them can't be grabbed there, and grids have no draggable lines because their cells are all one size. Each drag is one undo step, and Esc cancels it.
- Right-click a cell or a widget in it to insert or delete its row or column. Deleting removes the widgets that sit only in that track, and undo brings them back. In a table the same menu sets the track to fit its content, fill the spare space or use a fixed size.

The first edit by cell writes explicit `column` and `row` values to every child of that table, so nothing jumps. Pasted and duplicated widgets drop their old cell and take the next free one. Empty `auto` rows and columns are 16 pixels wide in the editor so they can be clicked; in preview mode and in the game they take no space.

| Key | Action |
| --- | --- |
| Ctrl+S, Ctrl+N, Ctrl+O | save, new, open |
| Ctrl+Z, Ctrl+Y (or Ctrl+Shift+Z) | undo, redo |
| Ctrl+X, Ctrl+C, Ctrl+V, Ctrl+D, Delete | cut, copy, paste, duplicate, delete the selection |
| Ctrl+A | select the selected widget and its siblings, or the root's children when the root is selected |
| Alt+Up, Alt+Down | move the selection among its siblings |
| F | toggle `fill` for the selected widgets in table or grid cells |
| Ctrl+=, Ctrl+-, Ctrl+0 | zoom in, zoom out, reset the view |
| P, Esc | enter and leave preview mode |
| Esc during a drag | cancel the drag |

Saving writes `config/bblib/ui/<namespace>/<path>.json` when that file already exists or when the game is not a development environment. Otherwise the editor looks upward from the game directory for `src/main/resources/assets/<namespace>` (including subprojects such as `common`) and saves into its `bblib/ui` folder, so the layout ends up in the mod's sources. A layout saved into sources is used straight away by `/bblib ui open`; other screens pick it up after the next build. File > Export Java copies the `JavaExporter` output to the clipboard and writes it to `config/bblib/ui/exports/`. Copy and paste of widgets and of whole layouts goes through the clipboard as JSON. View > Preview theme renders the canvas with another theme.

### Figma import

File > Import from Figma in the editor reads a frame through the Figma REST API and replaces the current layout with it. Paste a frame link (Copy link to selection in Figma; a file link imports the first frame), a [personal access token](https://www.figma.com/developers/api#access-tokens) with read access to file content, and a scale (Figma pixels per GUI pixel, so 2 for a design drawn at double size). The link, token and scale are kept in `config/bblib/figma.json` in plain text; leave the token field empty to use the `FIGMA_TOKEN` environment variable instead. File > Import again from Figma repeats the last import, for going back and forth between Figma and the game.

| In Figma | In the layout |
| --- | --- |
| Frame with vertical or horizontal auto layout | panel with `vertical` or `horizontal` layout; spacing becomes `gap`, the average padding `padding`, alignment `mainAlign` and `crossAlign`; wrapping auto layout becomes `flow` |
| Frame with grid auto layout | panel with `grid` layout and its column and row counts |
| Frame without auto layout | panel with `absolute` layout; children keep their position and size |
| Child set to Fill container | `weight` 1 along the parent's direction, `fill` across it; fixed sizes become the layout `width` or `height` |
| Text | `label`, or `text` when it has line breaks or a fixed width; a colored (not gray) fill becomes `color` |
| Line, or a rectangle 3 pixels thin or less | `separator` |
| Vector shapes | `spacer` of the same size |
| Hidden layer | left out |

A layer named after a widget type becomes that widget: `Button`, `Text field`, `checkbox`, `Dropdown` and so on, matched against the type names and display names, ignoring case, spaces and anything after `/`, `,`, `=` or `(` so component variants such as `Button/Primary, State=Default` work. A few common names are understood as well (`Input`, `Toggle`, `Select`, `Divider`, `Icon`). `#id` at the end of a name sets the widget id (`TextField#label`, or just `#label`). Text layers only take a type from their name when it has a `#`, because Figma names text layers after their content. A named widget takes its text from its first text layer: a button's or checkbox's `label`, a text field's `hint`, a text area's `placeholder`, the options of a dropdown or cycle button. A text layer named `title` inside a window frame becomes its title. The root frame becomes a panel with window chrome unless its name gives another type, and other frames with a fill get panel chrome.

Frames created by the BBLib Figma plugin (next section) also carry the original widget JSON, so an import restores properties Figma has no way to show (ids, ranges, registries, max lengths) and takes only positions, sizes and text from the design.

### Figma plugin

The Figma REST API cannot create designs, so the other direction, from a layout into Figma, goes through a small Figma plugin in [`figma-plugin/`](figma-plugin). In the Figma desktop app choose Plugins > Development > Import plugin from manifest and pick `figma-plugin/manifest.json`. Then, in the game, use File > Copy layout JSON in the editor, run the BBLib Layouts plugin in Figma, paste the JSON, pick a scale and press Create frame.

The plugin draws each widget as a frame in the dark theme's colors and names it `type#id`. It uses auto layout for vertical, horizontal, flow and grid panels, forms and tab panels, and plain frames with positions for absolute and anchor panels. Each frame stores its widget JSON as shared plugin data, and helper layers it adds for looks (window title bars, form row labels, tab strips) are marked so an import skips them. Edit the frames in Figma (move and resize them, change their text, reorder them in auto layout), copy the link of the root frame and import it with the same scale: the editor gets the stored properties back with the new positions, sizes and text. Text layers the plugin names after a property (`label`, `hint`, `value`, `title`) update that property. Changing a frame's auto layout direction in Figma replaces its stored layout with the one Figma shows.

### Layout inspector

Press **F7** while editing a layout to toggle the inspector, or use the editor's **View** menu.

`/bblib inspect` (development environments only) or `UiInspector.setEnabled(true)` overlays every BBLib screen with the widget tree: panels outlined in magenta, other widgets in cyan. Hovering a widget highlights it, outlines a panel's content area (inside its padding) in green, and shows a tooltip with its class and id, bounds, screen position, preferred size, non-default `LayoutData`, its own layout, padding and chrome, the parent and its layout, and whether it is hidden, disabled or focused. F8 copies a text dump of the hovered widget and everything under it to the clipboard and the log; with nothing hovered it dumps the whole screen. `UiInspector.dump(widget)` and `UiInspector.describe(widget)` return the same information from code.

### Cursor shapes, tasks and double clicks

`Widget.cursor()` returns a `CursorType` hint; text fields request an I-beam, buttons a hand, scrollbars and window edges the resize shapes. A client tick hook applies the resolved shape through the game's SDL cursors and resets it when the screen closes. `ClientTasks.later(Runnable)` queues work for the next client tick in insertion order. `UiRoot` detects double clicks and routes them to `Behavior.mouseDoubleClicked` and then `Widget.onMouseDoubleClicked`.

Minecraft 26.4.1 reads input through SDL, so its mouse buttons start at 1. BBLib converts them before they reach widgets, so `button` is still `0` for left, `1` for right and `2` for middle (`MouseButtons.LEFT`, `RIGHT` and `MIDDLE`). Use `MouseButtons.fromInput(event.button())` if you pass a vanilla `MouseButtonEvent` to `UiRoot` yourself. Key codes are SDL scancodes, so compare them with the `InputConstants.KEY_*` names, never raw numbers.

## Menu helpers

`MenuSync` wraps `ContainerData` with typed values: 32-bit ints split across two slots, fixed-point floats, booleans, enums, bitmasks and fluid stacks. Build it once in the menu constructor with `MenuSync.forSide(level.isClientSide())`, add values, and pass `sync.data()` to `addDataSlots`.

`ButtonIds` allocates vanilla button ids (`ids.next()`, `ids.range(6)`, `ids.range(Direction.class)`) so the client and `clickMenuButton` share the same id space. `MenuButtons.send(menu, id)` sends one.

For richer actions, implement `UiActionHandler` on the menu and call `BBNetworking.sendAction(menu, action, value, text)` from the client. The payload carries the container id and is only delivered to the matching open menu.

## Utility layer

- `color.Color` is an immutable RGBA value type with an `EMPTY` singleton (any fully transparent color collapses to it), canonical black and white alpha tables, `fromString` (`#RRGGBB`, `#AARRGGBB`, named words such as `light_blue`), `fromJson`, JSON, string and stream codecs, `withTint`, `lerp`, `addBrightness`, HSB conversion and a `MutableColor` subclass. `ColorTables` holds the 16 chat formatting colors and a 256 color palette.
- `math.Bits` (bit flags, packing, big-endian readers and writers, UUID lists), `XZ` and `ChunkDimPos` (chunk and region coordinates, region file names), `MathUtil` (interpolation, mapping, modulo, square spiral iteration).
- `text.FormatParser` parses `&`-style format codes with `&#RRGGBB`, the `&z` rainbow code and `{substitutions}`; `StringUtil` (id normalisation, number formatting with `K`/`M`/`B`, snake and camel case, property parsing), `TimeUtil`, `TooltipList`, `ComponentUtil` (`hotkeyTooltip`, `translatedDimension`, `withLinks`). Custom named text colors are collected through `RegisterTextColorsEvent.registerListener` and resolve in JSON text; the library registers `bblib:rainbow`.
- `item.ItemKey`, `FluidKey` and `ContainerKey` are hash keys (item and components, fluid and components, double chest halves in either order); `ItemStackSet` is an insertion-ordered set keyed that way; `ModNames` resolves display names by namespace; `FluidTextures` looks up still sprites and tints; `CraftingRemainderSetter.set(item, remainder)` assigns a crafting remainder after registration.
- `util.Lazy`, `OptionalBoolean`, `ChainedBooleanSupplier`, `BooleanConsumer`, `MapUtil`, `SearchTerms` (`@mod`, `#tag` and plain terms, all must match), `NbtUtil.getSizeInBytes`.
- `net.NetUtil`: `registerC2S`/`registerS2C` (server-side S2C registration without a client handler), channel-aware `sendTo`/`sendToAll`, an enum stream codec, and 7, 8 and 9 argument composite stream codecs.
- `client.ClientUtil`: `IS_CLIENT_OP`, `runLater`, `execClientCommand`, `handleClick(scheme, path)` for `http`, `https`, `file`, `command`, `static_method` and custom schemes (`CustomClickEvent`), and `registryAccess()`.

## NBT editor and commands

`/bblib nbtedit block <pos>`, `entity <entity>`, `player <player>` and `item` (all permission level 2) collect the target's data and info lines on the server, remember the session per player, and open `NbtEditScreen` on the client. The screen is a three-region form at 75% by 90% of the screen: tree rows (10 px, indented, per-type sprite, item stack preview for compounds that decode as item stacks), a toolbar with delete, rename, edit value and per-type add buttons, and copy, collapse all and expand all on the right. Leaf values are edited in a text overlay and written back as the same tag type, clamped to that type's range. `+`, `=`, `-` and Ctrl+C are hotkeys.

Strings use a lossless escaped representation: `\n` for newline, `\r` for carriage return, `\t` for tab, `\\` for a literal backslash, and `\uXXXX` for a UTF-16 character. Existing strings are preserved in full. Invalid escapes or values exceeding NBT's 65535-byte string limit disable acceptance rather than truncating the value.

On accept the client sends the edited compound back (if under 30000 bytes); the server checks permission level 2 and that the info matches the open session, then dispatches on `info.type` to `NbtResponseHandlers`. Block and entity targets retain their original dimension; entities are identified by UUID, and saves to block entities replaced while the editor was open are rejected. Built-in handlers cover `item`, `block`, `player` and `entity`; other mods register their own type strings with `NbtResponseHandlers.register`. `NbtEditInfo` builds info compounds and the blue `key: value` info lines in the same format so mods can open the editor for their own targets.

## JEI integration

`BBJeiPlugin` registers a global GUI handler that turns `UiRoot.ingredientUnderMouse()` into a clickable ingredient (item stacks and fluid stacks), so JEI's recipe and usage keys work over `ItemView`, `FluidGauge`, `PagedGrid` cells and NBT rows that look like item stacks. It also registers a ghost ingredient handler for every widget implementing `GhostIngredientTarget`.

## Mixins and access transformers

- `IdentifierMixin`: when `StringUtil.ignoreIdentifierErrors` is set, the namespace and path validation predicates accept any string.
- `TextColorMixin`: `TextColor.parseColor` consults the custom color registry first.
- `CompoundContainerAccessor`: exposes the two halves of a double chest container.
- `ItemCraftingRemainderMixin`: makes the crafting remainder settable.
- `MultilineTextFieldAccessor` (client): exposes the selection cursor used by `TextArea`.

The access transformer and matching access widener open `MultilineTextField$StringView`, make `TextColor` extendable with its constructor accessible, and expose `Minecraft.clientTickCount` for the rainbow color phase.

## Commands

Client: `/bblib playground` (the theme playground), `/bblib demo` (a screen that exercises every widget; development environments only, so it does not appear in a distributed pack), `/bblib inspect` (toggles the layout inspector; development environments only), `/bblib ui list`, `/bblib ui open <id>` and `/bblib ui edit [id]` (UI layouts and the editor; development environments only), `/bblib hud`, `/bblib theme <id>`, `/bblib themes`, `/bblib reload` (theme config and HUD layout).

Server: `/bblib nbtedit block|entity|player|item`.

## Files written on disk

- `config/bblib/themes.json`: default theme, global opacity, per-theme overrides.
- `config/bblib/hud.json`: HUD element placements.

## Layout of this repository

```
common/src/main/java/        shared toolkit, utilities, payloads, and service interfaces
common/src/main/resources/  assets, common mixins, access transformer and access widener
common/src/sharedTest/java/ regression tests compiled and run against both loaders
neoforge/src/main/          NeoForge entrypoints, service adapters, JEI integration, metadata
fabric/src/main/            Fabric entrypoints, service adapters, JEI integration, metadata
neoforge/src/test/          NeoForge-specific registration tests
fabric/src/test/            Fabric-specific registration and adapter tests
buildSrc/                   shared Gradle convention plugins
```

## License

BBLib is made available under two sets of terms, the PolyForm Shield License 1.0.0 and the PolyForm
Perimeter License 1.0.0, both reproduced in full in `LICENSE.md`. Your use of the software must comply
with both.
