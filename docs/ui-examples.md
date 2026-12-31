# BBLib UI examples

Four complete examples that go further than the snippets in the [README](../README.md). Each one compiles
against this branch (`26.4.1`), and each was opened in a running client when it was first written up.
Package declarations are left out; put the classes in your mod's client package.

The sources are kept in this repository as test code, in
`common/src/sharedTest/java/com/breakinblocks/bblib/examples` with the loader registration snippets in
each loader's `src/test/java`. They compile with every build, and `ExamplesDocTest` fails if a source and
its code block on this page stop matching.

1. [A settings form with validation](#1-a-settings-form-with-validation): `FormScreen`, rows of labelled
   controls, a draft that only applies on Accept, field and form validation.
2. [A list and detail window](#2-a-list-and-detail-window): `Window`, `ListView` with a custom row
   renderer, search, a context menu, a rename popup, a confirm dialog and toasts.
3. [A machine screen with synced values and actions](#3-a-machine-screen-with-synced-values-and-actions):
   a menu using `MenuSync`, `ButtonIds` and `UiActionHandler`, and a `BBContainerScreen` that shows and
   changes its state.
4. [A custom widget](#4-a-custom-widget): a star rating with its own size, painting, hover, click,
   scroll, tooltip and cursor.

Three rules run through all of them:

- `build()` runs again on every resize, so a screen keeps its state in fields and the widgets read
  that state. Never keep the only copy of something inside a widget.
- Widgets read suppliers every frame. A `Label`, `KeyValueRows` row or `enabledWhen` condition updates
  by itself when the value behind it changes; there is no refresh call.
- `Widget`'s own setters (`bounds`, `tooltip`, `enabledWhen` and the rest) are generic and return
  whatever type you assign them to. Setters declared on a widget class return that class:
  `IntField.range(...)` returns `IntField`, but `validation(...)` is declared on `TextField` and returns
  `TextField` even when called on an `IntField`. Configure a subclass in separate statements, as the
  examples do, when a chain would cross into its parent's setters.

## 1. A settings form with validation

A machine settings screen. It edits a copy of the settings, so Cancel and Escape throw the edits away and
Accept applies them in one step.

![Settings form](images/settings-form.png)

The settings object is plain data. Use whatever your mod already has; the screen only needs a way to copy
it and to copy it back.

```java
public final class MachineSettings {
    public enum RedstoneMode {
        IGNORED,
        HIGH,
        LOW,
        PULSE
    }

    public String label = "Grinder";
    public int radius = 8;
    public int minY = 0;
    public int maxY = 64;
    public boolean particles = true;
    public RedstoneMode redstone = RedstoneMode.IGNORED;
    public double volume = 0.5;

    public MachineSettings copy() {
        MachineSettings copy = new MachineSettings();
        copy.apply(this);
        return copy;
    }

    public void apply(MachineSettings other) {
        label = other.label;
        radius = other.radius;
        minY = other.minY;
        maxY = other.maxY;
        particles = other.particles;
        redstone = other.redstone;
        volume = other.volume;
    }
}
```

```java
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Insets;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.screen.FormScreen;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.widget.Checkbox;
import com.breakinblocks.bblib.ui.widget.Dropdown;
import com.breakinblocks.bblib.ui.widget.FormWindow;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.Slider;
import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MachineSettingsScreen extends FormScreen {
    private final MachineSettings target;
    private final MachineSettings draft;
    private final Set<String> takenLabels;

    public MachineSettingsScreen(@Nullable Screen parent, MachineSettings target, Set<String> takenLabels) {
        super(Component.literal("Machine Settings"), parent);
        this.target = target;
        this.draft = target.copy();
        this.takenLabels = takenLabels;
    }

    @Override
    protected Rect formBounds() {
        int w = Math.min(width - 20, 260);
        int h = Math.min(height - 20, 220);
        return new Rect((width - w) / 2, (height - h) / 2, w, h);
    }

    @Override
    protected void buildForm(FormWindow form) {
        form.mainInset(Insets.all(6));

        section(form, "General");
        TextField label = new TextField().maxLength(32).validation(s -> {
            if (s.isBlank()) return Component.literal("Enter a label");
            if (!s.equals(target.label) && takenLabels.contains(s)) return Component.literal("That label is taken");
            return null;
        });
        label.setValue(draft.label);
        label.responder(s -> draft.label = s.strip());
        row(form, "Label", label);

        IntField radius = new IntField().range(1, 32);
        radius.setValue(draft.radius);
        radius.onValue(v -> draft.radius = v);
        row(form, "Radius", radius);

        section(form, "Working height");
        IntField minY = new IntField().range(-64, 320);
        minY.setValue(draft.minY);
        minY.onValue(v -> draft.minY = v);
        row(form, "Lowest Y", minY);

        IntField maxY = new IntField().range(-64, 320);
        maxY.setValue(draft.maxY);
        maxY.onValue(v -> draft.maxY = v);
        maxY.validation(s -> maxY.intValue() >= minY.intValue() ? null : Component.literal("Highest Y is below lowest Y"));
        row(form, "Highest Y", maxY);

        section(form, "Behavior");
        Dropdown<MachineSettings.RedstoneMode> redstone = new Dropdown<>(List.of(MachineSettings.RedstoneMode.values()),
                mode -> Component.literal(TextUtil.prettify(mode.name().toLowerCase(Locale.ROOT))))
                .bind(() -> draft.redstone, mode -> draft.redstone = mode);
        row(form, "Redstone", redstone);
        row(form, "Effects", new Checkbox(Component.literal("Show particles"), draft.particles, v -> draft.particles = v));
        row(form, "Volume", new Slider(0, 1).bind(() -> draft.volume, v -> draft.volume = v).step(0.05)
                .formatter(v -> Component.literal(Math.round(v * 100) + "%")));

        form.validWhen(() -> draft.redstone != MachineSettings.RedstoneMode.PULSE || draft.radius <= 16,
                Component.literal("Pulse mode supports a radius of 16 or less"));
    }

    private static void section(FormWindow form, String title) {
        form.main().add(new Label(Component.literal(title)).header(true), LayoutData.filled().height(14).margin(new Insets(0, 6, 0, 2)));
    }

    private static void row(FormWindow form, String label, Widget control) {
        Panel row = new Panel().layout(LinearLayout.horizontal(6).crossAlign(Align.CENTER));
        row.add(new Label(Component.literal(label)).dim(), LayoutData.create().width(70));
        row.add(control, LayoutData.weighted(1).height(14));
        form.main().add(row, LayoutData.filled().height(18));
    }

    @Override
    protected void onAccept() {
        target.apply(draft);
        super.onAccept();
    }
}
```

Open it from a button or key handler:

```java
Minecraft.getInstance().setScreen(new MachineSettingsScreen(Minecraft.getInstance().screen, settings, otherLabels));
```

How it fits together:

- `FormScreen` supplies the window, the scrolling main region and the Accept and Cancel buttons.
  `formBounds()` is overridden because the default (75% by 90% of the screen) is far too big for seven rows.
- The main region is a vertical `LinearLayout` that does not stretch its children, so each row is added
  with `LayoutData.filled()` to take the full width, plus a fixed height. Inside a row, the label has a
  fixed width and the control takes the rest with `LayoutData.weighted(1)`, so every control lines up.
- Every control writes straight into `draft`: `responder` on the text field (it fires on every key),
  `onValue` on the number fields, and `bind(getter, setter)` on the dropdown, checkbox and slider.
  `onAccept()` copies the draft into the real settings and then calls `super.onAccept()`, which closes the
  screen.
- Validation sits where the rule belongs. "That label is taken" is about the label, so it goes on the
  label field. "Highest Y is below lowest Y" reads the other field but is shown on the field you would
  fix. "Pulse mode supports a radius of 16 or less" belongs to no single field, so it is a form-level
  `validWhen`. While any of them fails, Accept is disabled, the first message is shown in the bottom bar
  and on the Accept tooltip, and Shift+Enter focuses the first invalid field instead of accepting.
- The label validator lets the machine keep its own current label (`!s.equals(target.label)`), which is
  the usual shape for uniqueness checks.

## 2. A list and detail window

A waypoint manager: a searchable list on the left, details of the selected waypoint on the right, rename
and delete from buttons, a right-click menu or a double click.

![Waypoint window](images/waypoint-window.png)

```java
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.EditSession;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.screen.BBScreen;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.Confirm;
import com.breakinblocks.bblib.ui.widget.KeyValueRows;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.ListView;
import com.breakinblocks.bblib.ui.widget.MenuItem;
import com.breakinblocks.bblib.ui.widget.SearchBox;
import com.breakinblocks.bblib.ui.widget.TextField;
import com.breakinblocks.bblib.ui.widget.TextOverlay;
import com.breakinblocks.bblib.ui.widget.Toasts;
import com.breakinblocks.bblib.ui.widget.Window;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.ToIntFunction;

public class WaypointScreen extends BBScreen {
    public record Waypoint(String name, BlockPos pos, int color) {
    }

    private final List<Waypoint> waypoints;
    private String query = "";
    @Nullable
    private Waypoint selected;
    private ListView<Waypoint> list;
    private Button renameButton;

    public WaypointScreen(List<Waypoint> waypoints) {
        super(Component.literal("Waypoints"));
        this.waypoints = waypoints;
    }

    @Override
    protected void build(UiRoot root) {
        Window window = new Window(getTitle()).resizable(280, 160, 560, 360);
        window.setBounds(new Rect(0, 0, 320, 200));
        window.layout(LinearLayout.horizontal(6));
        window.add(buildListColumn(), LayoutData.weighted(1).fill(true));
        window.add(buildDetail(), LayoutData.create().width(120).fill(true));
        openCentered(window);
    }

    private Panel buildListColumn() {
        list = new ListView<>(() -> waypoints, this::renderRow)
                .rowHeight(20)
                .filter(w -> w.name().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
                .emptyText(Component.literal("No waypoints"))
                .onSelect(w -> selected = w)
                .onDoubleClick((w, button) -> rename(w))
                .onClick((w, button) -> {
                    if (button == 1) openContextMenu(w);
                });
        if (selected != null) list.selectItem(selected);
        SearchBox search = new SearchBox().onSearch(text -> {
            query = text;
            list.invalidateFilter();
        });
        search.setValue(query);
        Panel column = new Panel().layout(LinearLayout.vertical(4).fillCross(true));
        column.add(search, LayoutData.create().height(14));
        column.add(list, LayoutData.weighted(1));
        return column;
    }

    private Panel buildDetail() {
        Panel detail = new Panel().chrome(Panel.Chrome.INSET).padding(4).layout(LinearLayout.vertical(4).fillCross(true));
        detail.add(new Label(() -> Component.literal(selected == null ? "Nothing selected" : selected.name())).title());
        detail.add(new KeyValueRows().rowHeight(11)
                .row(Component.literal("X"), () -> coordinate(BlockPos::getX))
                .row(Component.literal("Y"), () -> coordinate(BlockPos::getY))
                .row(Component.literal("Z"), () -> coordinate(BlockPos::getZ)));
        renameButton = new Button(Component.literal("Rename"), () -> rename(selected)).enabledWhen(() -> selected != null);
        Button delete = new Button(Component.literal("Delete"), this::confirmDelete).enabledWhen(() -> selected != null);
        detail.add(renameButton, LayoutData.create().height(14));
        detail.add(delete, LayoutData.create().height(14));
        return detail;
    }

    private Component coordinate(ToIntFunction<BlockPos> axis) {
        return Component.literal(selected == null ? "-" : Integer.toString(axis.applyAsInt(selected.pos())));
    }

    private void renderRow(UiGraphics g, Waypoint w, int index, Rect row, boolean hovered, boolean isSelected) {
        g.box(new Rect(row.x() + 4, row.y() + 5, 10, 10), 0xFF000000 | w.color(), g.color(ColorToken.BORDER_OUT));
        g.text(Component.literal(w.name()), row.x() + 18, row.y() + 2, g.color(isSelected ? ColorToken.ACCENT : ColorToken.TEXT));
        g.text(Component.literal(w.pos().toShortString()), row.x() + 18, row.y() + 11, g.color(ColorToken.TEXT_DIM));
    }

    private void openContextMenu(Waypoint w) {
        root.openContextMenu(List.of(
                MenuItem.title(Component.literal(w.name())),
                MenuItem.of(Component.literal("Rename"), () -> rename(w)),
                MenuItem.separator(),
                MenuItem.of(Component.literal("Delete"), () -> delete(w)).confirm(Component.literal("Delete " + w.name() + "?"))));
    }

    private void rename(@Nullable Waypoint w) {
        if (w == null) return;
        TextField field = new TextField().maxLength(32).validation(s -> {
            String name = s.strip();
            if (name.isEmpty()) return Component.literal("Enter a name");
            boolean taken = waypoints.stream().anyMatch(other -> other != w && other.name().equalsIgnoreCase(name));
            return taken ? Component.literal("That name is already used") : null;
        });
        TextOverlay overlay = new TextOverlay(Component.literal("Rename waypoint"), field, w.name());
        overlay.onAccept(text -> {
            Waypoint renamed = new Waypoint(text.strip(), w.pos(), w.color());
            waypoints.set(waypoints.indexOf(w), renamed);
            list.invalidateFilter();
            list.selectItem(renamed, true);
        });
        overlay.open(root, renameButton, 0, renameButton.height(), EditSession.of(accepted -> {
        }));
    }

    private void confirmDelete() {
        Waypoint w = selected;
        if (w == null) return;
        Confirm.ask(root, Component.literal("Delete waypoint"), Component.literal("Delete " + w.name() + "? This cannot be undone."),
                () -> delete(w));
    }

    private void delete(Waypoint w) {
        waypoints.remove(w);
        list.invalidateFilter();
        list.clearSelection();
        selected = null;
        Toasts.info(Component.literal("Waypoint deleted"), Component.literal(w.name()));
    }
}
```

Open it with the list it should edit (a mutable list, because the screen adds and removes entries):

```java
Minecraft.getInstance().setScreen(new WaypointScreen(waypoints));
```

How it fits together:

- The window uses a horizontal `LinearLayout`. The list column takes the spare width with
  `LayoutData.weighted(1)`, the detail panel has a fixed width, and both use `fill(true)` to take the full
  height.
- `ListView` reads its items from a supplier. It draws the hover and selection tint itself, so the row
  renderer only draws the content. Rows are 20 pixels tall to fit two lines of text.
- The filtered list is cached. Call `invalidateFilter()` whenever the search text changes or the list is
  edited in place, or the view keeps showing the old rows.
- `onClick` passes the mouse button, so button 1 (right click) opens the context menu. The menu's Delete
  row uses `MenuItem.confirm(...)`, which asks for a second click inside the menu. The Delete button goes
  through `Confirm.ask` instead, which shows a modal yes or no dialog. Use whichever fits; both are shown
  here.
- The rename popup is a `TextOverlay` around a validated `TextField`. Its ✓ button stays disabled and
  shows the message on its tooltip while the name is empty or already used, and Enter does nothing until
  the name is valid. The `EditSession` reports whether the popup was accepted or cancelled; this example
  does not need the result.
- `selectItem(renamed, true)` selects the renamed waypoint and calls `onSelect`, which updates `selected`.
  The one-argument `selectItem` selects without calling it, which is what the rebuild below wants.
- Because `build()` runs again on a resize, `buildListColumn()` puts the saved search text back into the
  new search box and selects the saved waypoint in the new list.
- Closing the window with its close box closes the screen too, because it was the only thing open.

## 3. A machine screen with synced values and actions

A grinder with an energy buffer, a lubricant tank, a progress bar, a start and stop button, a mode
selector and a rename button. The menu carries the state to the client and the actions back to the server.

![Grinder screen](images/grinder-screen.png)

The screenshot has no machine behind the menu, so the energy bar and tank are empty and the progress bar
shows its stopped state.

The menu needs something to read on the server. In a real mod that is your block entity; here it is an
interface, so the example stays about the menu and the screen.

```java
import com.breakinblocks.bblib.fluid.FluidStack;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;

public interface Grinder {
    enum Mode {
        DUST,
        GRAVEL,
        SAND
    }

    Container items();

    float progress();

    int energy();

    int energyCapacity();

    FluidStack lubricant();

    Mode mode();

    void setMode(Mode mode);

    boolean isRunning();

    void setRunning(boolean running);

    void setCustomName(String name);

    boolean stillValid(Player player);
}
```

```java
import com.breakinblocks.bblib.fluid.FluidStack;
import com.breakinblocks.bblib.menu.ButtonIds;
import com.breakinblocks.bblib.menu.MenuSync;
import com.breakinblocks.bblib.net.UiActionHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class GrinderMenu extends AbstractContainerMenu implements UiActionHandler {
    public static final int TANK_CAPACITY = 8000;
    public static final int ACTION_RENAME = 1;
    public static final int MAX_NAME_LENGTH = 32;

    private static final ButtonIds BUTTONS = new ButtonIds();
    public static final int TOGGLE = BUTTONS.next();
    public static final ButtonIds.Range MODE = BUTTONS.range(Grinder.Mode.class);

    @Nullable
    private final Grinder grinder;
    private final MenuSync.FloatValue progress;
    private final MenuSync.IntValue energy;
    private final MenuSync.IntValue capacity;
    private final MenuSync.FluidValue lubricant;
    private final MenuSync.EnumValue<Grinder.Mode> mode;
    private final MenuSync.BoolValue running;

    public GrinderMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public GrinderMenu(int id, Inventory inventory, @Nullable Grinder grinder) {
        super(ExampleMenus.GRINDER.get(), id);
        this.grinder = grinder;

        MenuSync sync = MenuSync.forSide(inventory.player.level().isClientSide());
        progress = sync.addFraction(() -> grinder.progress());
        energy = sync.addInt(() -> grinder.energy());
        capacity = sync.addInt(() -> grinder.energyCapacity());
        lubricant = sync.addFluid(() -> grinder.lubricant());
        mode = sync.addEnum(Grinder.Mode.class, () -> grinder.mode());
        running = sync.addBool(() -> grinder.isRunning());
        addDataSlots(sync.data());

        Container items = grinder != null ? grinder.items() : new SimpleContainer(2);
        addSlot(new Slot(items, 0, 44, 35, Slot.Section.INPUT));
        addSlot(new Slot(items, 1, 116, 35, Slot.Section.RESULT));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 162, Slot.Section.HOTBAR));
        }
    }

    public float progress() {
        return progress.get();
    }

    public int energy() {
        return energy.get();
    }

    public float energyFraction() {
        int max = capacity.get();
        return max <= 0 ? 0f : energy.get() / (float) max;
    }

    public FluidStack lubricant() {
        return lubricant.get();
    }

    public Grinder.Mode mode() {
        Grinder.Mode current = mode.get();
        return current == null ? Grinder.Mode.DUST : current;
    }

    public boolean isRunning() {
        return running.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (grinder == null) return false;
        if (id == TOGGLE) {
            grinder.setRunning(!grinder.isRunning());
            return true;
        }
        if (MODE.contains(id)) {
            grinder.setMode(MODE.decode(id, Grinder.Mode.class));
            return true;
        }
        return false;
    }

    @Override
    public boolean handleUiAction(ServerPlayer player, int action, int value, String text) {
        if (grinder == null || action != ACTION_RENAME) return false;
        String name = text.strip();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) return false;
        grinder.setCustomName(name);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return grinder == null || grinder.stillValid(player);
    }
}
```

```java
import com.breakinblocks.bblib.net.BBNetworking;
import com.breakinblocks.bblib.ui.core.EditSession;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.screen.BBContainerScreen;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.CycleButton;
import com.breakinblocks.bblib.ui.widget.FluidGauge;
import com.breakinblocks.bblib.ui.widget.ProgressBar;
import com.breakinblocks.bblib.ui.widget.SlotDecor;
import com.breakinblocks.bblib.ui.widget.StatBar;
import com.breakinblocks.bblib.ui.widget.TextField;
import com.breakinblocks.bblib.ui.widget.TextOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.Locale;

public class GrinderScreen extends BBContainerScreen<GrinderMenu> {
    private Button renameButton;

    public GrinderScreen(GrinderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 186);
    }

    @Override
    protected void build(UiRoot root) {
        installWindowBackground();

        root.add(new SlotDecor(44, 35, 1, 1));
        root.add(new SlotDecor(116, 35, 1, 1));
        root.add(SlotDecor.playerInventory(8, 104));
        root.add(SlotDecor.hotbar(8, 162));

        root.add(new ProgressBar(new Rect(66, 39, 44, 10), menu::progress)
                .blockedWhen(() -> !menu.isRunning())
                .tooltip(() -> List.of(Component.literal(Math.round(menu.progress() * 100) + "%"))));
        root.add(new FluidGauge(new Rect(152, 18, 16, 52), menu::lubricant, GrinderMenu.TANK_CAPACITY));

        root.add(new Button(Component.empty(), () -> sendButton(GrinderMenu.TOGGLE))
                .label(() -> Component.literal(menu.isRunning() ? "Stop" : "Start"))
                .bounds(8, 58, 40, 14));
        root.add(CycleButton.ofEnum(Grinder.Mode.class, m -> Component.literal(TextUtil.prettify(m.name().toLowerCase(Locale.ROOT))))
                .bind(menu::mode, m -> sendButton(GrinderMenu.MODE.id(m)))
                .bounds(52, 58, 46, 14));
        renameButton = new Button(Component.literal("Rename"), this::rename).bounds(102, 58, 46, 14);
        root.add(renameButton);

        root.add(new StatBar(menu::energyFraction, 0xFFE0B458)
                .label(() -> Component.literal(TextUtil.abbreviate(menu.energy()) + " FE"))
                .bounds(8, 78, 140, 15));
    }

    private void rename() {
        TextField field = new TextField().maxLength(GrinderMenu.MAX_NAME_LENGTH)
                .validator(s -> !s.isBlank(), Component.literal("Enter a name"));
        TextOverlay overlay = new TextOverlay(Component.literal("Rename grinder"), field, getTitle().getString());
        overlay.onAccept(name -> BBNetworking.sendAction(menu, GrinderMenu.ACTION_RENAME, 0, name.strip()));
        overlay.open(root, renameButton, 0, renameButton.height(), EditSession.of(accepted -> {
        }));
    }
}
```

Register the menu type and the screen the way your loader does it. The `MenuType` constructor is private
in vanilla; NeoForge and Fabric both make it accessible, so create the type in loader code, not in a
shared common module. On NeoForge:

```java
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NeoForgeRegistration {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "examplemod");
    public static final DeferredHolder<MenuType<?>, MenuType<GrinderMenu>> GRINDER =
            MENUS.register("grinder", () -> new MenuType<>(GrinderMenu::new, FeatureFlags.VANILLA_SET));

    public static final class Client {
        public static final DependentDeferredRegister.MenuScreen SCREENS = DependentDeferredRegister.createMenuScreens("examplemod");
        public static final DeferredHolder<MenuScreens.ScreenConstructor<?, ?>, MenuScreens.ScreenConstructor<GrinderMenu, GrinderScreen>> GRINDER_SCREEN =
                SCREENS.registerScreen(GRINDER, GrinderScreen::new);
    }
}
```

Register `MENUS` on your mod event bus, and register `Client.SCREENS` on the same bus from client-only
code. The screen sits in its own nested class so a dedicated server never loads `GrinderScreen`. On Fabric:

```java
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class FabricRegistration {
    public static final MenuType<GrinderMenu> GRINDER = Registry.register(BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath("examplemod", "grinder"), new MenuType<>(GrinderMenu::new, FeatureFlags.VANILLA_SET));

    public static void registerScreens() {
        MenuScreens.ScreenConstructor<GrinderMenu, GrinderScreen> screen = GrinderScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(GRINDER), screen);
    }
}
```

Touch `FabricRegistration` from your `ModInitializer` so the type registers during startup, and call
`registerScreens` from your `ClientModInitializer`.

`ExampleMenus.GRINDER` in the menu constructor stands for wherever your mod keeps the registered type:
one of the `GRINDER` fields above, or a `Supplier` in your common module that each loader fills in. Open
the menu from the block's use method on the server:

```java
player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new GrinderMenu(id, inventory, grinder), title));
```

How it fits together:

- One constructor serves both sides. The server passes the grinder; the client passes `null` through the
  two-argument constructor that the menu type calls. `MenuSync.forSide(...)` builds a server sync that
  reads the suppliers and a client sync that only stores what arrives, so the client never runs the
  lambdas that would read the null grinder.
- Values must be added in the same order on both sides. Using one constructor guarantees that.
  `addInt` takes two vanilla data slots, because vanilla sends each slot as a short.
- `ButtonIds` gives every button a number both sides agree on. `next()` reserves one id, `range(Mode.class)`
  reserves one per enum constant. The screen sends `MODE.id(mode)` with `sendButton`, and the menu turns it
  back into a mode with `MODE.decode(id, Mode.class)` in `clickMenuButton`.
- A button id cannot carry text, so the rename goes through `BBNetworking.sendAction(menu, action, value,
  text)`. BBLib delivers it only to the matching open menu on the server, which handles it in
  `handleUiAction`. Check the text again on the server; the client-side validator is only for the player's
  benefit.
- The screen's root covers the menu image, so widget positions are relative to the image's top-left
  corner, the same space the menu's slot positions use. `SlotDecor` takes those slot positions directly.
- Every widget reads the menu's getters, so the bar, gauge, button label and mode follow the synced values
  with no update code. `blockedWhen` turns the progress bar red while the grinder is stopped.
- `quickMoveStack` returns nothing here, which turns shift-clicking off. Shift-click handling is ordinary
  vanilla menu code and has nothing to do with BBLib.

## 4. A custom widget

A star rating that previews on hover, sets on click, steps with the mouse wheel and shows the value in a
tooltip.

![Star rating](images/star-rating.png)

```java
import com.breakinblocks.bblib.math.MathUtil;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.UiSounds;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class StarRating extends Widget {
    private static final int STAR = 9;
    private static final int GAP = 2;

    private final int max;
    private IntSupplier value = () -> 0;
    private IntConsumer onChange = v -> {
    };
    private int hoveredStar;

    public StarRating(int max) {
        this.max = max;
        tooltip(() -> List.of(Component.literal((hoveredStar > 0 ? hoveredStar : value.getAsInt()) + " / " + max)));
    }

    public StarRating bind(IntSupplier value, IntConsumer onChange) {
        this.value = value;
        this.onChange = onChange;
        return this;
    }

    @Override
    protected Size measure() {
        return new Size(max * STAR + (max - 1) * GAP, STAR);
    }

    @Override
    @Nullable
    public CursorType cursor() {
        return isEnabled() ? CursorType.HAND : null;
    }

    private int starAt(double lx) {
        return MathUtil.clamp((int) (lx / (STAR + GAP)) + 1, 1, max);
    }

    private void set(int stars) {
        int clamped = MathUtil.clamp(stars, 0, max);
        if (clamped == value.getAsInt()) return;
        onChange.accept(clamped);
        UiSounds.click();
    }

    @Override
    protected void onMouseMoved(double lx, double ly) {
        hoveredStar = isEnabled() ? starAt(lx) : 0;
    }

    @Override
    protected void onMouseExit() {
        hoveredStar = 0;
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (button != 0) return false;
        int star = starAt(lx);
        set(star == value.getAsInt() ? 0 : star);
        return true;
    }

    @Override
    protected boolean onMouseScrolled(double lx, double ly, double scrollX, double scrollY) {
        if (scrollY == 0) return false;
        set(value.getAsInt() + (scrollY > 0 ? 1 : -1));
        return true;
    }

    @Override
    protected void paint(UiGraphics g) {
        int shown = hoveredStar > 0 ? hoveredStar : value.getAsInt();
        int lit = g.color(!isEnabled() ? ColorToken.TEXT_DISABLED : hoveredStar > 0 ? ColorToken.ACCENT_DIM : ColorToken.ACCENT);
        int unlit = g.color(ColorToken.BORDER_SOFT);
        int top = (height() - STAR) / 2;
        for (int i = 0; i < max; i++) {
            int x = i * (STAR + GAP);
            int color = i < shown ? lit : unlit;
            for (int row = 0; row < STAR; row++) {
                int half = STAR / 2 - Math.abs(row - STAR / 2);
                g.hLine(x + STAR / 2 - half, x + STAR / 2 + half, top + row, color);
            }
        }
    }
}
```

Use it like any built-in widget:

```java
row.add(new StarRating(5).bind(() -> rating, v -> rating = v));
```

What a custom widget needs:

- `measure()` returns the preferred size. Layouts use it unless `LayoutData` sets a size.
- `paint(UiGraphics)` draws in local coordinates, from `(0, 0)` to `(width(), height())`. Colors come from
  `ColorToken`s, so the widget follows the active theme and any resource pack override.
- Mouse handlers also receive local coordinates. `Widget` drops clicks and scrolls while the widget is
  hidden or disabled.
- `onMouseMoved` and `onMouseExit` track hover. A panel only sends mouse moves to the child under the
  mouse, so no bounds check is needed. Mouse moves still arrive while the widget is disabled, which is why
  `onMouseMoved` checks `isEnabled()`.
- Return `true` from a handler to consume the event.
- `cursor()` asks for the hand cursor, and the tooltip is an ordinary `tooltip(Supplier)` set in the
  constructor.
- `bind(getter, setter)` matches the built-in controls: the widget never stores the value, it reads it
  every frame and reports changes.
