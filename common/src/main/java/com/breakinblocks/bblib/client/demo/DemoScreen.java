package com.breakinblocks.bblib.client.demo;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Validator;
import com.breakinblocks.bblib.ui.debug.UiInspector;
import com.breakinblocks.bblib.ui.form.Binder;
import com.breakinblocks.bblib.ui.form.EditorRegistry;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Anchor;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.AnchorLayout;
import com.breakinblocks.bblib.ui.layout.FlowLayout;
import com.breakinblocks.bblib.ui.layout.GridLayout;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.screen.BBScreen;
import com.breakinblocks.bblib.ui.screen.ThemePlaygroundScreen;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.widget.Accordion;
import com.breakinblocks.bblib.ui.widget.Avatar;
import com.breakinblocks.bblib.ui.widget.CommandPalette;
import com.breakinblocks.bblib.ui.widget.DataTable;
import com.breakinblocks.bblib.ui.widget.EmptyState;
import com.breakinblocks.bblib.ui.widget.HoverCard;
import com.breakinblocks.bblib.ui.widget.Kbd;
import com.breakinblocks.bblib.ui.widget.Popover;
import com.breakinblocks.bblib.ui.widget.Sheet;
import com.breakinblocks.bblib.ui.widget.Switch;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.Checkbox;
import com.breakinblocks.bblib.ui.widget.ConfirmButton;
import com.breakinblocks.bblib.ui.widget.CycleButton;
import com.breakinblocks.bblib.ui.widget.DecimalField;
import com.breakinblocks.bblib.ui.widget.Dropdown;
import com.breakinblocks.bblib.ui.widget.EntityView;
import com.breakinblocks.bblib.ui.widget.FluidGauge;
import com.breakinblocks.bblib.ui.widget.FormRows;
import com.breakinblocks.bblib.ui.widget.Graph;
import com.breakinblocks.bblib.ui.widget.IdField;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.ItemView;
import com.breakinblocks.bblib.ui.widget.KeyValueRows;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.ListEditor;
import com.breakinblocks.bblib.ui.widget.ListView;
import com.breakinblocks.bblib.ui.widget.MenuBar;
import com.breakinblocks.bblib.ui.widget.MenuItem;
import com.breakinblocks.bblib.ui.widget.NumberStepper;
import com.breakinblocks.bblib.ui.widget.PagedGrid;
import com.breakinblocks.bblib.ui.widget.ProgressBar;
import com.breakinblocks.bblib.ui.widget.Prompt;
import com.breakinblocks.bblib.ui.widget.ScrollPanel;
import com.breakinblocks.bblib.ui.widget.SegmentedControl;
import com.breakinblocks.bblib.ui.widget.Separator;
import com.breakinblocks.bblib.ui.widget.Slider;
import com.breakinblocks.bblib.ui.widget.SlotDecor;
import com.breakinblocks.bblib.ui.widget.StatBar;
import com.breakinblocks.bblib.ui.widget.SwitchPanel;
import com.breakinblocks.bblib.ui.widget.TabPanel;
import com.breakinblocks.bblib.ui.widget.TextBlock;
import com.breakinblocks.bblib.ui.widget.TextField;
import com.breakinblocks.bblib.ui.widget.Toasts;
import com.breakinblocks.bblib.ui.widget.ToggleButton;
import com.breakinblocks.bblib.ui.widget.Viewport3D;
import com.breakinblocks.bblib.ui.widget.Window;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import com.breakinblocks.bblib.fluid.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DemoScreen extends BBScreen {
    private enum Mode {
        WHITELIST,
        BLACKLIST,
        IGNORE
    }

    private float progress;
    private int fluidAmount = 3500;
    private int windowCount;
    private boolean toggleState;
    private Mode mode = Mode.WHITELIST;
    private double sliderValue = 40;
    private int stepperValue = 16;
    private String typed = "";
    private String formName = "Steve";
    private int formLimit = 16;
    private boolean formEnabled = true;
    private Mode formMode = Mode.WHITELIST;
    private double formVolume = 0.5;
    private double formRatio = 1.25;
    private String dialogResult = "None yet";
    private Mode editorMode = Mode.WHITELIST;
    private final List<String> formTags = new ArrayList<>(List.of("boss", "night", "rare"));
    @Nullable
    private Window mainWindow;

    public DemoScreen(@Nullable Screen parent) {
        super(Component.translatable("gui.bblib.demo.title"), parent);
    }

    @Override
    protected void build(UiRoot root) {
        root.layout(AnchorLayout.INSTANCE);
        Window main = new Window(getTitle()).resizable(240, 160, 600, 400);
        main.setBounds(new Rect(0, 0, Math.min(width - 20, 340), Math.min(height - 20, 230)));
        mainWindow = main;

        TabPanel tabs = new TabPanel();
        tabs.addTab(Component.translatable("gui.bblib.demo.controls"), buildControls());
        tabs.addTab(Component.translatable("gui.bblib.demo.data"), buildData());
        tabs.addTab(Component.translatable("gui.bblib.demo.lists"), buildLists());
        tabs.addTab(Component.translatable("gui.bblib.demo.three_d"), build3d());
        tabs.addTab(Component.translatable("gui.bblib.demo.layout"), buildLayout());
        tabs.addTab(Component.translatable("gui.bblib.demo.forms"), buildForms());
        tabs.addTab(Component.translatable("gui.bblib.demo.components"), buildComponents(root));
        main.layout(LinearLayout.vertical(0).fillCross(true));
        main.add(buildMenuBar(main), LayoutData.create().height(MenuBar.DEFAULT_HEIGHT));
        main.add(tabs, LayoutData.weighted(1));
        openCentered(main);
    }

    private MenuBar buildMenuBar(Window main) {
        return new MenuBar()
                .menu("File", () -> List.of(
                        MenuItem.of(Component.translatable("gui.bblib.demo.new_window"), this::spawnWindow),
                        MenuItem.of(Component.translatable("gui.bblib.demo.modal"), this::openModal),
                        MenuItem.separator(),
                        MenuItem.of(Component.translatable("gui.bblib.demo.close"), main::close)))
                .menu("View", () -> {
                    List<MenuItem> themes = new ArrayList<>();
                    for (var id : Themes.ids()) {
                        themes.add(MenuItem.of(Component.literal(id.toString()), () -> setTheme(Themes.find(id))));
                    }
                    return List.of(
                            MenuItem.of(Component.literal("Layout inspector: " + (UiInspector.isEnabled() ? "on" : "off")), UiInspector::toggle),
                            MenuItem.subMenu(Component.translatable("gui.bblib.demo.theme"), themes),
                            MenuItem.of(Component.translatable("gui.bblib.playground.title"), () -> Minecraft.getInstance().gui.setScreen(new ThemePlaygroundScreen(this))));
                })
                .menu("Help", () -> List.of(
                        MenuItem.of(Component.literal("About"), () -> Toasts.info(Component.literal("BBLib"), Component.literal("Widget demo")))));
    }

    private record Mob(String name, int health, int damage) {
    }

    private Panel buildComponents(UiRoot root) {
        ScrollPanel scroll = new ScrollPanel().layout(LinearLayout.vertical(6).fillCross(true)).padding(4);
        Panel actions = new Panel().layout(FlowLayout.create(4, 4));
        Button popover = new Button(Component.literal("Popover"), () -> {
        }).outline();
        popover.onPress(() -> Popover.open(popover, new Panel().layout(LinearLayout.vertical(3)).with(
                new Label(Component.literal("Popover")).title(),
                new Label(Component.literal("Anchored to the button")).dim())));
        Button hover = new Button(Component.literal("Hover me"), () -> {
        }).ghost();
        HoverCard.attach(hover, () -> new Panel().layout(LinearLayout.horizontal(4)).with(
                new Avatar().initials("BB"), new Label(Component.literal("Hover card")).title()));
        actions.add(popover);
        actions.add(hover);
        actions.add(new Button(Component.literal("Sheet"), () -> {
            Sheet sheet = new Sheet(Sheet.Side.RIGHT, 150, Component.literal("Settings"));
            sheet.content().layout(LinearLayout.vertical(4).fillCross(true));
            sheet.content().add(new Switch(Component.literal("Particles"), true, v -> {
            }));
            sheet.content().add(new Switch(Component.literal("Sounds"), false, v -> {
            }));
            sheet.open(root);
        }).secondary());
        actions.add(new Button(Component.literal("Commands"), this::openCommandPalette).secondary());
        actions.add(new Kbd("Ctrl"));
        actions.add(new Kbd("K"));
        scroll.add(actions);

        Accordion accordion = new Accordion();
        accordion.add(Component.literal("What is BBLib?"), new TextBlock(Component.literal("A GUI toolkit and utility library for Breakin Blocks mods.")), true);
        accordion.add(Component.literal("Can I theme it?"), new TextBlock(Component.literal("Yes. Open the theme playground from the View menu.")));
        accordion.add(Component.literal("Does it animate?"), new TextBlock(Component.literal("Unless reduce_motion is set in the theme config.")));
        scroll.add(accordion);

        DataTable<Mob> table = new DataTable<>();
        table.column(Component.literal("Mob"), 1.5f, m -> Component.literal(m.name())).sortable(Comparator.comparing(Mob::name));
        table.column(Component.literal("Health"), 1f, m -> Component.literal(Integer.toString(m.health()))).sortable(Comparator.comparingInt(Mob::health));
        table.column(Component.literal("Damage"), 1f, m -> Component.literal(Integer.toString(m.damage()))).sortable(Comparator.comparingInt(Mob::damage));
        table.rows(List.of(new Mob("Zombie", 20, 3), new Mob("Skeleton", 20, 4), new Mob("Creeper", 20, 49), new Mob("Enderman", 40, 7),
                new Mob("Blaze", 20, 6), new Mob("Wither", 300, 8), new Mob("Warden", 500, 30), new Mob("Piglin", 16, 5)));
        table.onActivate(m -> Toasts.info(Component.literal(m.name()), Component.literal(m.health() + " health")));
        scroll.add(table, LayoutData.create().height(80));

        scroll.add(new EmptyState(Component.literal("No waypoints")).description(Component.literal("Waypoints you add show up here."))
                .action(Component.literal("Add waypoint"), () -> {
                }));
        return scroll;
    }

    @Override
    protected List<CommandPalette.Command> commands() {
        return List.of(
                CommandPalette.Command.of(Component.literal("New window"), this::spawnWindow),
                CommandPalette.Command.of(Component.literal("Open modal"), this::openModal),
                CommandPalette.Command.of(Component.literal("Theme playground"), () -> Minecraft.getInstance().gui.setScreen(new ThemePlaygroundScreen(this))),
                CommandPalette.Command.of(Component.literal("Toggle layout inspector"), Component.literal("F7"), UiInspector::toggle));
    }

    private Panel buildForms() {
        ScrollPanel scroll = new ScrollPanel().layout(LinearLayout.vertical(0).fillCross(true)).padding(4);
        scroll.layout(LinearLayout.vertical(0));
        TextField name = new TextField().validator(s -> !s.isBlank(), Component.literal("Enter a name"));
        IntField limit = new IntField().range(1, 64);
        DecimalField ratio = new DecimalField().range(0.5, 2).step(0.25).places(2);
        Dropdown<Mode> modeBox = new Dropdown<>(List.of(Mode.values()), m -> Component.literal(TextUtil.prettify(m.name().toLowerCase(Locale.ROOT))));
        Checkbox enabled = new Checkbox(Component.literal("Run when loaded"));
        Slider volume = new Slider(0, 1).step(0.05).formatter(v -> Component.literal(Math.round(v * 100) + "%"));
        Binder binder = new Binder()
                .text(name, () -> formName, v -> formName = v)
                .integer(limit, () -> formLimit, v -> formLimit = v)
                .decimal(ratio, () -> formRatio, v -> formRatio = v)
                .dropdown(modeBox, () -> formMode, v -> formMode = v)
                .checkbox(enabled, () -> formEnabled, v -> formEnabled = v)
                .slider(volume, () -> formVolume, v -> formVolume = v)
                .load();
        FormRows form = new FormRows()
                .section("Profile")
                .row("Name", name)
                .row("Limit", limit)
                .row("Ratio", ratio)
                .section("Behavior")
                .row("Mode", modeBox)
                .row("Enabled", enabled)
                .row("Volume", volume)
                .row("Hidden unless enabled", new Label(Component.literal("Only visible while Enabled is ticked")).visibleWhen(enabled::isChecked))
                .section("Lists")
                .row(Component.literal("Tags"), new ListEditor<>(formTags, Component::literal)
                        .addPrompt(done -> Prompt.text(root, Component.literal("Add tag"), Component.literal("Tag"), "",
                                Validator.of(s -> !s.isBlank() && !formTags.contains(s.strip()), Component.literal("Enter a new tag")), text -> done.accept(text.strip())))
                        .confirmRemove(tag -> Component.literal("Remove the tag " + tag + "?")), 76)
                .section("Editors")
                .row("Type", CycleButton.ofEnum(Mode.class, m -> Component.literal(TextUtil.prettify(m.name().toLowerCase(Locale.ROOT))))
                        .bind(() -> editorMode, m -> editorMode = m))
                .row(Component.literal("Editor"), new SwitchPanel<>(() -> editorMode, modeEditors()::create), 34)
                .section("Pickers")
                .row("Item", IdField.items())
                .row("Mob", IdField.entities())
                .row("Effect", IdField.effects())
                .row("Sound", IdField.sounds())
                .row("Enchantment", IdField.enchantments())
                .section("Dialogs")
                .row("Open", new Panel().layout(LinearLayout.horizontal(4)).with(
                        new Button(Component.literal("Text"), this::promptText).size(50, 14),
                        new Button(Component.literal("Choose"), this::promptChoose).size(50, 14)))
                .row("Result", new Label(() -> Component.literal(dialogResult)))
                .full(new Label(() -> Component.literal("Saved: " + formName + ", " + formLimit + ", " + formRatio + ", " + formMode + ", " + formEnabled)).dim())
                .buttons(binder.resetButton().size(50, 14), binder.applyButton().size(50, 14));
        scroll.add(form);
        return scroll;
    }

    private EditorRegistry<Mode> modeEditors() {
        return new EditorRegistry<Mode>()
                .when(m -> m == Mode.WHITELIST, m -> new FormRows().row("Allow", new TextField().hint(Component.literal("minecraft:diamond"))))
                .when(m -> m == Mode.BLACKLIST, m -> new FormRows().row("Block", new TextField().hint(Component.literal("minecraft:dirt"))))
                .fallback(m -> new Label(Component.literal("Nothing to configure for " + m.name().toLowerCase(Locale.ROOT))).dim());
    }

    private void promptText() {
        Prompt.text(root, Component.literal("Rename"), Component.literal("New name"), formName,
                Validator.of(s -> !s.isBlank(), Component.literal("Enter a name")), value -> dialogResult = "Text: " + value);
    }

    private void promptChoose() {
        Prompt.choose(root, Component.literal("Pick a color"), List.of(DyeColor.values()),
                color -> Component.literal(TextUtil.prettify(color.getSerializedName())), color -> dialogResult = "Chose " + color.getSerializedName());
    }

    private Panel buildControls() {
        Panel page = new Panel().layout(LinearLayout.vertical(4)).padding(4);
        Panel row1 = new Panel().layout(FlowLayout.create(4, 4));
        row1.add(new Button(Component.literal("Button"), () -> progress = 0f).size(60, 14));
        row1.add(new ToggleButton(Component.literal("On"), Component.literal("Off")).bind(() -> toggleState, v -> toggleState = v).size(50, 14));
        row1.add(CycleButton.ofEnum(Mode.class, m -> Component.literal(TextUtil.prettify(m.name().toLowerCase(Locale.ROOT))))
                .bind(() -> mode, m -> mode = m).size(80, 14));
        row1.add(new ConfirmButton(Component.literal("Delete"), Component.literal("Confirm?"), () -> stepperValue = 0).size(60, 14));
        row1.add(new Button(Component.translatable("gui.bblib.demo.new_window"), this::spawnWindow).size(80, 14));
        row1.add(new Button(Component.translatable("gui.bblib.demo.modal"), this::openModal).size(80, 14));
        row1.preferredSize(300, 36);
        page.add(row1, LayoutData.filled().height(36));

        Panel row2 = new Panel().layout(LinearLayout.horizontal(6));
        row2.add(new Checkbox(Component.literal("Checkbox"), true, v -> {
        }).size(80, 12));
        row2.add(SegmentedControl.ofEnum(Mode.class, m -> Component.literal(m.name().substring(0, 1) + m.name().substring(1).toLowerCase(Locale.ROOT)))
                .bind(() -> mode, m -> mode = m).size(150, 14));
        page.add(row2, LayoutData.filled().height(14));

        page.add(new Slider(0, 100, sliderValue, v -> sliderValue = v).step(1).label(Component.literal("Slider")).size(200, 12), LayoutData.create().width(200).height(12));
        page.add(new NumberStepper(0, 999, stepperValue, v -> stepperValue = v).steps(1, 10, 64).size(90, 14), LayoutData.create().width(90).height(14));

        Panel row3 = new Panel().layout(LinearLayout.horizontal(6));
        row3.add(new TextField().hint(Component.literal("Type here")).maxLength(32).onCommit(v -> typed = v).size(120, 14));
        row3.add(new Dropdown<>(Themes::ids, id -> Component.literal(id.getPath()))
                .bind(Themes::getDefaultId, id -> {
                    Themes.setDefault(id);
                    root.setTheme(Themes.getDefault());
                }).size(100, 14));
        page.add(row3, LayoutData.filled().height(14));

        page.add(new Label(() -> Component.literal("Committed: " + typed + "  mode=" + mode + "  slider=" + Math.round(sliderValue) + "  stepper=" + stepperValue)).dim(), LayoutData.filled().height(10));
        page.add(new Slider(0.2, 1.0, 1.0, v -> {
            if (mainWindow != null) mainWindow.alpha((float) v);
        }).step(0.05).label(Component.translatable("gui.bblib.demo.opacity")).formatter(v -> Component.literal(TextUtil.percent(v))).size(140, 12), LayoutData.create().width(140).height(12));
        return page;
    }

    private Panel buildData() {
        Panel page = new Panel().layout(LinearLayout.horizontal(6)).padding(4);
        Panel left = new Panel().layout(LinearLayout.vertical(4));
        left.add(new ProgressBar(() -> progress).size(120, 9));
        left.add(new ProgressBar(() -> progress).vertical().size(12, 40));
        left.add(new StatBar(() -> progress, 0xFF7FD46B).label(Component.literal("Experience")).size(120, 16));
        left.add(new StatBar(() -> 1f - progress, 0xFFE0556A).label(Component.literal("Health")).size(120, 16));
        left.add(new KeyValueRows()
                .row(Component.literal("Speed"), () -> Component.literal(TextUtil.decimal(progress * 120, 1) + " RPM"))
                .row(Component.literal("Torque"), () -> Component.literal(TextUtil.decimal(40 + progress * 10, 1) + " Nm"))
                .row(Component.literal("Status"), () -> Component.literal(progress > 0.5f ? "Running" : "Idle"), () -> progress > 0.5f ? root.theme().color(ColorToken.POSITIVE) : root.theme().color(ColorToken.NEGATIVE))
                .size(120, 27));
        page.add(left, LayoutData.weighted(1f).fill(true));

        Panel right = new Panel().layout(LinearLayout.vertical(4));
        right.add(new Graph(() -> progress * 100f).size(90, 32));
        right.add(new FluidGauge(() -> new FluidStack(Fluids.WATER, fluidAmount), 8000).size(16, 40));
        right.add(new Label(() -> Component.literal(TextUtil.abbreviate(fluidAmount * 137L))).dim());
        page.add(right, LayoutData.create().width(90).fill(true));
        return page;
    }

    private Panel buildLists() {
        Panel page = new Panel().layout(LinearLayout.horizontal(6)).padding(4);
        List<String> entries = new ArrayList<>();
        for (int i = 1; i <= 40; i++) entries.add("Entry " + i);
        ListView<String> list = ListView.simple(() -> entries, Component::literal)
                .rowHeight(12)
                .emptyText(Component.literal("Nothing here"))
                .rowTooltip(s -> List.of(Component.literal(s), Component.literal("Click to select").withStyle(ChatFormatting.GRAY)));
        page.add(list, LayoutData.weighted(1f).fill(true));

        List<ItemStack> stacks = new ArrayList<>();
        BuiltInRegistries.ITEM.forEach(item -> {
            if (stacks.size() < 120 && item != Items.AIR) stacks.add(new ItemStack(item));
        });
        page.add(PagedGrid.items(() -> stacks, 6).size(6 * 18 + 8, 18 * 5), LayoutData.create().width(6 * 18 + 8).fill(true));

        ScrollPanel scroll = new ScrollPanel().layout(LinearLayout.vertical(2)).padding(2);
        for (int i = 0; i < 12; i++) {
            int index = i;
            scroll.add(new Button(Component.literal("Scrolled " + i), () -> progress = index / 12f).size(70, 12));
        }
        page.add(scroll, LayoutData.create().width(84).fill(true));
        return page;
    }

    private Panel build3d() {
        Panel page = new Panel().layout(LinearLayout.horizontal(6)).padding(4);
        page.add(new EntityView(() -> Minecraft.getInstance().player).scale(30).size(70, 90), LayoutData.create().width(70).fill(true));
        page.add(new EntityView(() -> Minecraft.getInstance().player).scale(30).followMouse(false).spin(2f).size(70, 90), LayoutData.create().width(70).fill(true));
        page.add(Viewport3D.ofBlock(() -> Blocks.CRAFTING_TABLE.defaultBlockState()).baseScale(24).size(90, 90), LayoutData.create().width(90).fill(true));
        page.add(new ItemView(new ItemStack(Items.DIAMOND_PICKAXE)).slotBackground(true), LayoutData.create().size(18, 18));
        return page;
    }

    private Panel buildLayout() {
        Panel page = new Panel().layout(GridLayout.split(2, 2, 4, 4)).padding(4);
        Panel anchored = new Panel().chrome(Panel.Chrome.INSET).layout(AnchorLayout.INSTANCE);
        for (Anchor anchor : Anchor.values()) {
            anchored.add(new Label(Component.literal(anchor.name().substring(0, 2))).size(12, 8), LayoutData.anchored(anchor, 0, 0).margin(2));
        }
        page.add(anchored, LayoutData.filled());

        Panel flow = new Panel().chrome(Panel.Chrome.INSET).layout(FlowLayout.create(2, 2)).padding(2);
        for (int i = 0; i < 14; i++) {
            flow.add(new Button(Component.literal(Integer.toString(i))).size(18, 12));
        }
        page.add(flow, LayoutData.filled());

        Panel grid = new Panel().chrome(Panel.Chrome.INSET).layout(GridLayout.slots(4)).padding(2);
        grid.add(new SlotDecor(1, 1, 4, 2), LayoutData.create().span(4, 2));
        page.add(grid, LayoutData.filled());

        Panel text = new Panel().chrome(Panel.Chrome.PANEL).header(Component.literal("Text")).padding(3).layout(LinearLayout.vertical(2));
        text.add(new TextBlock(Component.literal("Wrapped text blocks reflow to the panel width, and panels can carry headers, insets and window chrome from the active theme.")).align(Align.START), LayoutData.filled());
        text.add(Separator.horizontal(), LayoutData.filled().height(3));
        text.add(new Label(Component.literal("Axis: " + Axis.HORIZONTAL)).dim());
        page.add(text, LayoutData.filled());
        return page;
    }

    private void spawnWindow() {
        windowCount++;
        Window window = new Window(Component.literal("Window " + windowCount)).resizable(80, 50, 300, 300).collapsible(true);
        window.setBounds(new Rect(20 + windowCount * 12, 20 + windowCount * 12, 140, 90));
        window.layout(LinearLayout.vertical(3));
        window.add(new Label(Component.literal("Drag the title bar")).dim());
        window.add(new Button(Component.literal("Close"), window::close).size(60, 12));
        openWindow(window);
    }

    private void openModal() {
        Panel modal = new Panel().chrome(Panel.Chrome.WINDOW).padding(8).layout(LinearLayout.vertical(6));
        modal.setSize(180, 70);
        modal.add(new TextBlock(Component.translatable("gui.bblib.demo.modal_body")), LayoutData.filled());
        modal.add(new Button(Component.translatable("gui.bblib.demo.close"), () -> root.popLayer()).size(60, 14), LayoutData.create().crossAlign(Align.CENTER));
        pushModal(modal);
    }

    @Override
    public void tick() {
        super.tick();
        progress = (progress + 0.01f) % 1f;
        fluidAmount = (fluidAmount + 37) % 8000;
    }
}
