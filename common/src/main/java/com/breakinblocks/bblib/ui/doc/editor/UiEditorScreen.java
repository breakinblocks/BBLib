package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Validator;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.debug.UiInspector;
import com.breakinblocks.bblib.ui.doc.JavaExporter;
import com.breakinblocks.bblib.ui.doc.PropertySpec;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiLayouts;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetType;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import com.breakinblocks.bblib.ui.doc.figma.FigmaClient;
import com.breakinblocks.bblib.ui.geom.Insets;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.layout.TrackSize;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.screen.BBScreen;
import com.breakinblocks.bblib.ui.util.Modifiers;
import com.breakinblocks.bblib.ui.widget.Confirm;
import com.breakinblocks.bblib.ui.widget.DialogWindow;
import com.breakinblocks.bblib.ui.widget.FormRows;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.ListView;
import com.breakinblocks.bblib.ui.widget.MenuBar;
import com.breakinblocks.bblib.ui.widget.MenuItem;
import com.breakinblocks.bblib.ui.widget.Prompt;
import com.breakinblocks.bblib.ui.widget.ScrollPanel;
import com.breakinblocks.bblib.ui.widget.TextArea;
import com.breakinblocks.bblib.ui.widget.TextField;
import com.breakinblocks.bblib.ui.widget.Toasts;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class UiEditorScreen extends BBScreen {
    private static final Set<String> SEEDED = Set.of("text", "label", "title", "options", "item");
    private static final int LEFT_WIDTH = 112;
    private static final String TABLE_CATEGORY = "Containers";
    private static final Validator<String> PIXELS_VALIDATOR = Validator.of(s -> {
        try {
            return Integer.parseInt(s.strip()) >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }, Component.literal("Enter a size in pixels"));

    private record TreeRow(UiNode node, int depth) {
    }

    private record PaletteRow(@Nullable WidgetType<?> type, String category, boolean table) {
    }

    public record CellTarget(UiNode table, int column, int row) {
    }

    private record InsertPoint(UiNode parent, int index) {
    }

    private static final class ActiveDrag {
        final List<UiNode> nodes;
        @Nullable
        final PaletteRow row;
        final String label;
        final double grabX;
        final double grabY;
        @Nullable
        final EditorHistory.State before;
        final boolean wasDirty;
        @Nullable
        EditorRules.Drop drop;
        int treeRow = -1;
        int treeZone;
        double lastX = -1;
        double lastY = -1;

        ActiveDrag(List<UiNode> nodes, @Nullable PaletteRow row, String label, double grabX, double grabY, @Nullable EditorHistory.State before, boolean wasDirty) {
            this.nodes = nodes;
            this.row = row;
            this.label = label;
            this.grabX = grabX;
            this.grabY = grabY;
            this.before = before;
            this.wasDirty = wasDirty;
        }
    }

    private UiDocument document;
    @Nullable
    private ResourceLocation layoutId;
    @Nullable
    private Path file;
    private boolean dirty;
    @Nullable
    private UiNode selected;
    private final LinkedHashSet<UiNode> selection = new LinkedHashSet<>();
    @Nullable
    private CellTarget targetCell;
    @Nullable
    private ResourceLocation previewTheme;
    private Component message = Component.empty();
    private final EditorHistory history = new EditorHistory();
    private final EditorCanvas canvas;
    private final List<TreeRow> treeRows = new ArrayList<>();
    private final List<PaletteRow> paletteRows = new ArrayList<>();
    @Nullable
    private ListView<TreeRow> tree;
    @Nullable
    private ListView<PaletteRow> palette;
    @Nullable
    private ScrollPanel properties;
    @Nullable
    private ActiveDrag activeDrag;
    private boolean propertiesStale;

    public UiEditorScreen(@Nullable ResourceLocation id, @Nullable Screen parent) {
        super(Component.literal("UI editor"), parent);
        canvas = new EditorCanvas(this);
        UiDocument existing = id == null ? null : UiLayouts.get(id);
        document = existing != null ? existing : UiDocument.blank(id == null ? "Untitled" : id.getPath());
        layoutId = id;
        selectOnly(document.root());
    }

    public static void open(@Nullable ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new UiEditorScreen(id, mc.screen));
    }

    public UiDocument document() {
        return document;
    }

    @Nullable
    public UiNode selected() {
        return selected;
    }

    @Nullable
    public CellTarget targetCell() {
        return targetCell;
    }

    void setTargetCell(@Nullable CellTarget target) {
        targetCell = target;
        if (target != null) message("Column " + (target.column() + 1) + ", row " + (target.row() + 1) + ": pick a widget from the palette or paste one");
    }

    public boolean isSelected(@Nullable UiNode node) {
        return selection.contains(node);
    }

    public boolean isGroup() {
        return selection.size() > 1;
    }

    public int selectionCount() {
        return selection.size();
    }

    public List<UiNode> group() {
        return EditorRules.topLevel(document.root(), selection);
    }

    @Nullable
    public ResourceLocation layoutId() {
        return layoutId;
    }

    public boolean isDirty() {
        return dirty;
    }

    @Override
    protected void build(UiRoot root) {
        Panel main = new Panel() {
            @Override
            protected void paintForeground(UiGraphics g) {
                super.paintForeground(g);
                paintDragLabel(g);
            }
        };
        main.layout(LinearLayout.vertical(0));
        main.background((panel, g) -> g.fill(panel.localRect(), g.color(ColorToken.WINDOW_BG)));
        main.setBounds(new Rect(0, 0, width, height));
        root.add(main);
        main.add(menuBar(), LayoutData.create().height(MenuBar.DEFAULT_HEIGHT).fill(true));

        Panel body = new Panel().layout(LinearLayout.horizontal(2)).padding(2);
        main.add(body, LayoutData.weighted(1).fill(true));

        Panel left = new Panel().layout(LinearLayout.vertical(2));
        body.add(left, LayoutData.create().width(LEFT_WIDTH).fill(true));

        Panel palettePanel = new Panel().layout(LinearLayout.vertical(0)).chrome(Panel.Chrome.PANEL).header(Component.literal("Widgets")).padding(1);
        left.add(palettePanel, LayoutData.weighted(1).fill(true));
        rebuildPalette();
        palette = new ListView<>(() -> paletteRows, this::renderPaletteRow).rowHeight(11).selectable(false).background(false);
        palette.rowDrag(new ListView.RowDrag<>() {
            @Override
            public boolean begin(PaletteRow row) {
                if (canvas.isPreviewing() || row.type() == null && !row.table()) return false;
                activeDrag = new ActiveDrag(List.of(), row, row.table() ? "Table..." : row.type().displayName(), 0, 0, null, dirty);
                return true;
            }

            @Override
            public void moved(double screenX, double screenY) {
                dragMoved(screenX, screenY);
            }

            @Override
            public void dropped(double screenX, double screenY) {
                finishDrag(screenX, screenY);
            }

            @Override
            public void clicked(PaletteRow row) {
                if (row.table()) insertTablePrompt(null, null);
                else if (row.type() != null) insert(newNode(row.type()), null);
            }
        });
        palette.rowTooltip(row -> row.type() == null ? List.of() : List.of(Component.literal(row.type().name()).withStyle(s -> s.withColor(0xAAAAAA))));
        palettePanel.add(palette, LayoutData.weighted(1).fill(true));

        Panel treePanel = new Panel().layout(LinearLayout.vertical(0)).chrome(Panel.Chrome.PANEL).header(Component.literal("Structure")).padding(1);
        left.add(treePanel, LayoutData.weighted(1.2f).fill(true));
        tree = new ListView<>(() -> treeRows, this::renderTreeRow).rowHeight(11).background(false);
        tree.onSelect(row -> {
            if (Modifiers.ctrl()) toggleSelect(row.node());
            else if (Modifiers.shift()) addSelect(row.node());
            else if (!isGroup() || !isSelected(row.node())) select(row.node());
        });
        tree.onClick((row, button) -> {
            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                selectForMenu(row.node());
                openNodeMenu(row.node(), null, 0, 0);
            }
        });
        tree.rowDrag(new ListView.RowDrag<>() {
            @Override
            public boolean begin(TreeRow row) {
                if (canvas.isPreviewing() || row.node() == document.root() || Modifiers.ctrl() || Modifiers.shift()) return false;
                beginDrag(isGroup() && isSelected(row.node()) ? group() : List.of(row.node()), 0, 0, false);
                return true;
            }

            @Override
            public void moved(double screenX, double screenY) {
                dragMoved(screenX, screenY);
            }

            @Override
            public void dropped(double screenX, double screenY) {
                finishDrag(screenX, screenY);
            }

            @Override
            public void clicked(TreeRow row) {
                if (isGroup() && isSelected(row.node()) && !Modifiers.ctrl() && !Modifiers.shift()) select(row.node());
            }
        });
        treePanel.add(tree, LayoutData.weighted(1).fill(true));

        body.add(canvas, LayoutData.weighted(1).fill(true));

        properties = new ScrollPanel().padding(3);
        properties.layout(LinearLayout.vertical(0));
        properties.chrome(Panel.Chrome.PANEL).header(Component.literal("Properties"));
        body.add(properties, LayoutData.create().width(Math.max(140, Math.min(190, width / 4))).fill(true));

        Label status = new Label(Component.empty()).text(this::statusText).dim();
        status.tooltip(() -> {
            Path target = file != null ? file : layoutId != null ? LayoutFiles.saveTarget(layoutId) : null;
            return target == null ? List.of() : List.of(Component.literal(LayoutFiles.describe(target)));
        });
        main.add(status, LayoutData.create().height(11).fill(true).margin(new Insets(3, 1, 3, 0)));

        if (previewTheme != null) canvas.theme(Themes.find(previewTheme));
        canvas.rebuild();
        refreshTree();
        refreshProperties();
    }

    private MenuBar menuBar() {
        return new MenuBar()
                .menu("File", () -> List.of(
                        MenuItem.of(Component.literal("New...  Ctrl+N"), this::newLayout),
                        MenuItem.of(Component.literal("Open...  Ctrl+O"), this::openPrompt),
                        MenuItem.of(Component.literal("Save  Ctrl+S"), this::save),
                        MenuItem.of(Component.literal("Save as..."), this::saveAs),
                        MenuItem.of(Component.literal("Reload from disk"), this::reload).enabled(layoutId != null),
                        MenuItem.separator(),
                        MenuItem.of(Component.literal("Import from Figma..."), this::importFromFigma),
                        MenuItem.of(Component.literal("Import again from Figma"), this::reimportFromFigma).enabled(!FigmaClient.loadSettings().lastLink().isBlank()),
                        MenuItem.of(Component.literal("Export Java"), this::exportJava),
                        MenuItem.of(Component.literal("Copy layout JSON"), this::copyDocument),
                        MenuItem.of(Component.literal("Paste layout JSON"), this::pasteDocument),
                        MenuItem.separator(),
                        MenuItem.of(Component.literal("Close"), this::onEscape)))
                .menu("Edit", () -> List.of(
                        MenuItem.of(Component.literal("Undo  Ctrl+Z"), this::undo).enabled(history.canUndo()),
                        MenuItem.of(Component.literal("Redo  Ctrl+Y"), this::redo).enabled(history.canRedo()),
                        MenuItem.separator(),
                        MenuItem.of(Component.literal("Cut  Ctrl+X"), this::cut).enabled(canEditSelected()),
                        MenuItem.of(Component.literal("Copy  Ctrl+C"), this::copyNode).enabled(selected != null),
                        MenuItem.of(Component.literal("Paste  Ctrl+V"), this::pasteNode),
                        MenuItem.of(Component.literal("Duplicate  Ctrl+D"), this::duplicate).enabled(canEditSelected()),
                        MenuItem.of(Component.literal("Delete  Del"), this::delete).enabled(canEditSelected()),
                        MenuItem.of(Component.literal("Select all  Ctrl+A"), this::selectAll),
                        MenuItem.separator(),
                        MenuItem.of(Component.literal("Move up  Alt+Up"), () -> moveSelected(-1)).enabled(canEditSelected()),
                        MenuItem.of(Component.literal("Move down  Alt+Down"), () -> moveSelected(1)).enabled(canEditSelected()),
                        MenuItem.of(Component.literal((fillsCell() ? "> " : "") + "Fill cell  F"), this::toggleFillCell).enabled(canFillCell()),
                        MenuItem.of(Component.literal("Wrap in panel"), this::wrapInPanel).enabled(canEditSelected() && !isGroup()),
                        MenuItem.of(Component.literal(selected != null && "formwindow".equals(selected.type()) ? "Convert to window" : "Convert to form window"),
                                this::convertSelected).enabled(!isGroup() && selected != null && EditorRules.convertedWindowType(selected) != null),
                        MenuItem.of(Component.literal("Select parent"), this::selectParent).enabled(canEditSelected())))
                .menu("Insert", () -> insertItems(null))
                .menu("Arrange", this::arrangeItems)
                .menu("View", () -> List.of(
                        MenuItem.of(Component.literal(canvas.isPreviewing() ? "Stop preview  P" : "Preview  P"), this::togglePreview),
                        MenuItem.of(Component.literal(UiInspector.isEnabled() ? "Hide inspector  F7" : "Show inspector  F7"),
                                UiInspector::toggle).enabled(!canvas.isPreviewing()),
                        MenuItem.of(Component.literal(canvas.showsGrid() ? "Hide grid" : "Show grid"), () -> canvas.setGrid(!canvas.showsGrid())),
                        MenuItem.separator(),
                        MenuItem.of(Component.literal("Zoom in  Ctrl+="), () -> canvas.setZoom(canvas.zoom() + 0.25f)),
                        MenuItem.of(Component.literal("Zoom out  Ctrl+-"), () -> canvas.setZoom(canvas.zoom() - 0.25f)),
                        MenuItem.of(Component.literal("Reset view  Ctrl+0"), canvas::resetView),
                        MenuItem.separator(),
                        MenuItem.subMenu(Component.literal("Preview theme"), themeItems())));
    }

    private List<UiNode> arrangeable() {
        if (isGroup()) return group();
        return selected == null ? List.of() : List.of(selected);
    }

    private boolean canArrange() {
        return !canvas.isPreviewing() && EditorRules.canArrange(document, arrangeable());
    }

    private List<MenuItem> arrangeItems() {
        boolean align = canArrange();
        boolean distribute = align && arrangeable().size() >= 3;
        return List.of(
                MenuItem.of(Component.literal("Align left"), () -> align(EditorRules.Align.LEFT)).enabled(align),
                MenuItem.of(Component.literal("Align center"), () -> align(EditorRules.Align.CENTER)).enabled(align),
                MenuItem.of(Component.literal("Align right"), () -> align(EditorRules.Align.RIGHT)).enabled(align),
                MenuItem.separator(),
                MenuItem.of(Component.literal("Align top"), () -> align(EditorRules.Align.TOP)).enabled(align),
                MenuItem.of(Component.literal("Align middle"), () -> align(EditorRules.Align.MIDDLE)).enabled(align),
                MenuItem.of(Component.literal("Align bottom"), () -> align(EditorRules.Align.BOTTOM)).enabled(align),
                MenuItem.separator(),
                MenuItem.of(Component.literal("Distribute horizontally"), () -> distribute(true)).enabled(distribute),
                MenuItem.of(Component.literal("Distribute vertically"), () -> distribute(false)).enabled(distribute));
    }

    private void align(EditorRules.Align how) {
        List<UiNode> nodes = arrangeable();
        UiNode parent = nodes.isEmpty() ? null : document.root().parentOf(nodes.get(0));
        List<Rect> rects = canvas.boundsOf(nodes);
        Rect area = parent == null ? null : canvas.contentAreaOf(parent);
        if (rects == null || area == null) return;
        applyOffsets(nodes, EditorRules.alignOffsets(rects, how, area), "Aligned");
    }

    private void distribute(boolean horizontal) {
        List<UiNode> nodes = arrangeable();
        List<Rect> rects = canvas.boundsOf(nodes);
        if (rects != null) applyOffsets(nodes, EditorRules.distributeOffsets(rects, horizontal), "Distributed");
    }

    private void applyOffsets(List<UiNode> nodes, List<int[]> offsets, String done) {
        if (offsets.stream().allMatch(offset -> offset[0] == 0 && offset[1] == 0)) {
            message("Already in place");
            return;
        }
        recordUndo(null);
        for (int i = 0; i < nodes.size(); i++) {
            int[] position = EditorRules.position(document, nodes.get(i));
            EditorRules.setPosition(document, nodes.get(i), position[0] + offsets.get(i)[0], position[1] + offsets.get(i)[1]);
        }
        documentChanged(false);
        refreshProperties();
        message(done + " " + nodes.size() + (nodes.size() == 1 ? " widget" : " widgets"));
    }

    private List<MenuItem> themeItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItem.of(Component.literal((previewTheme == null ? "> " : "") + "Default"), () -> setPreviewTheme(null)));
        for (ResourceLocation id : Themes.ids()) {
            items.add(MenuItem.of(Component.literal((id.equals(previewTheme) ? "> " : "") + id), () -> setPreviewTheme(id)));
        }
        return items;
    }

    private void setPreviewTheme(@Nullable ResourceLocation id) {
        previewTheme = id;
        canvas.theme(id == null ? null : Themes.find(id));
    }

    private List<MenuItem> insertItems(@Nullable UiNode container) {
        Map<String, List<MenuItem>> byCategory = new LinkedHashMap<>();
        for (WidgetType<?> type : WidgetTypes.all()) {
            byCategory.computeIfAbsent(type.category(), c -> new ArrayList<>())
                    .add(MenuItem.of(Component.literal(type.displayName()), () -> insert(newNode(type), container)));
        }
        byCategory.computeIfAbsent(TABLE_CATEGORY, c -> new ArrayList<>())
                .add(MenuItem.of(Component.literal("Table..."), () -> insertTablePrompt(container, null)));
        List<MenuItem> items = new ArrayList<>();
        byCategory.forEach((category, entries) -> items.add(MenuItem.subMenu(Component.literal(category), entries)));
        return items;
    }

    private void rebuildPalette() {
        paletteRows.clear();
        Map<String, List<WidgetType<?>>> byCategory = new LinkedHashMap<>();
        for (WidgetType<?> type : WidgetTypes.all()) {
            byCategory.computeIfAbsent(type.category(), c -> new ArrayList<>()).add(type);
        }
        byCategory.forEach((category, types) -> {
            paletteRows.add(new PaletteRow(null, category, false));
            for (WidgetType<?> type : types) paletteRows.add(new PaletteRow(type, category, false));
            if (category.equals(TABLE_CATEGORY)) paletteRows.add(new PaletteRow(null, category, true));
        });
    }

    private void renderPaletteRow(com.breakinblocks.bblib.ui.render.UiGraphics g, PaletteRow row, int index, Rect rect, boolean hovered, boolean selectedRow) {
        if (row.type() == null && !row.table()) {
            g.text(Component.literal(row.category()), rect.x() + 2, rect.y() + 2, g.color(ColorToken.TEXT_TITLE), false);
            return;
        }
        if (hovered) Painter.hoverTint(g, rect);
        g.text(Component.literal(row.table() ? "Table..." : row.type().displayName()), rect.x() + 8, rect.y() + 2, g.color(hovered ? ColorToken.TEXT : ColorToken.TEXT_DIM), false);
    }

    private void renderTreeRow(com.breakinblocks.bblib.ui.render.UiGraphics g, TreeRow row, int index, Rect rect, boolean hovered, boolean selectedRow) {
        boolean inSelection = selection.contains(row.node());
        if (inSelection) {
            Painter.selectionTint(g, rect);
        } else if (hovered) {
            Painter.hoverTint(g, rect);
        }
        int x = rect.x() + 2 + row.depth() * 6;
        if (row.depth() > 0) g.hLine(x - 5, x - 2, rect.y() + 5, g.color(ColorToken.BORDER_SOFT));
        ColorToken color = inSelection ? ColorToken.ACCENT : row.node() == document.root() ? ColorToken.TEXT_TITLE : ColorToken.TEXT;
        g.text(Component.literal(describe(row.node())), x, rect.y() + 2, g.color(color), false);
        if (activeDrag == null || activeDrag.treeRow != index) return;
        int accent = g.color(ColorToken.ACCENT);
        if (activeDrag.treeZone == 0) g.outline(rect, accent);
        else g.fill(new Rect(x, activeDrag.treeZone < 0 ? rect.y() : rect.bottom() - 1, Math.max(1, rect.right() - x), 1), accent);
    }

    private void paintDragLabel(UiGraphics g) {
        if (activeDrag == null) return;
        Component text = Component.literal(activeDrag.label);
        int x = (int) g.localMouseX() + 8;
        int y = (int) g.localMouseY() + 6;
        boolean droppable = activeDrag.drop != null;
        g.fill(new Rect(x, y, g.textWidth(text) + 4, 10), g.color(droppable ? ColorToken.ACCENT : ColorToken.WINDOW_BG));
        g.text(text, x + 2, y + 1, droppable ? 0xFF000000 : g.color(ColorToken.TEXT_DIM), false);
    }

    @Nullable
    EditorRules.Drop activeDrop() {
        return activeDrag == null ? null : activeDrag.drop;
    }

    List<UiNode> draggedNodes() {
        return activeDrag == null ? List.of() : activeDrag.nodes;
    }

    void beginDrag(List<UiNode> nodes, double grabX, double grabY, boolean live) {
        String label = nodes.size() == 1 ? describe(nodes.get(0)) : nodes.size() + " widgets";
        activeDrag = new ActiveDrag(nodes, null, label, grabX, grabY, live ? state() : null, dirty);
    }

    void dragMoved(double screenX, double screenY) {
        ActiveDrag active = activeDrag;
        if (active == null) return;
        active.lastX = screenX;
        active.lastY = screenY;
        active.drop = null;
        active.treeRow = -1;
        EditorRules.Drop drop = canvas.dropAt(screenX - canvas.screenX(), screenY - canvas.screenY(), active.nodes, active.grabX, active.grabY);
        boolean live = active.before != null;
        if (drop != null && !(live && drop.parent() == document.root().parentOf(active.nodes.get(0)))) active.drop = drop;
        if (drop == null) dragOverTree(active, screenX, screenY);
    }

    private void dragOverTree(ActiveDrag active, double screenX, double screenY) {
        if (tree == null) return;
        double ly = tree.fromScreenY(screenY);
        int index = tree.indexAt(tree.fromScreenX(screenX), ly);
        if (index < 0 || index >= treeRows.size()) return;
        Rect rect = tree.rowRect(index);
        double fraction = (ly - rect.y()) / Math.max(1, rect.h());
        UiNode node = treeRows.get(index).node();
        EditorRules.Drop drop = EditorRules.treeDrop(document.root(), node, fraction, active.nodes);
        if (drop == null) return;
        active.drop = drop;
        active.treeRow = index;
        active.treeZone = drop.parent() == node ? 0 : fraction < 0.5 ? -1 : 1;
    }

    void finishDrag(double screenX, double screenY) {
        dragMoved(screenX, screenY);
        ActiveDrag finished = activeDrag;
        activeDrag = null;
        if (finished == null) return;
        EditorRules.Drop drop = finished.drop;
        if (drop != null && finished.row != null) {
            if (finished.row.table()) insertTablePrompt(null, drop);
            else if (finished.row.type() != null) applyDrop(List.of(newNode(finished.row.type())), drop, null);
        } else if (drop != null) {
            applyDrop(finished.nodes, drop, finished.before);
        } else if (finished.before != null) {
            commitEdit(finished.before);
            refreshProperties();
        }
    }

    private void applyDrop(List<UiNode> nodes, EditorRules.Drop drop, @Nullable EditorHistory.State before) {
        if (EditorRules.dropBlocked(document.root(), nodes, drop)) {
            message("That widget does not fit there");
            return;
        }
        EditorHistory.State prior = before != null ? before : state();
        boolean swap = nodes.size() == 1 && drop.hasCell() && EditorRules.cellMove(drop.parent(), nodes.get(0), drop.column(), drop.row()) == EditorRules.CellMove.SWAPPED;
        if (!EditorRules.moveNodes(document, nodes, drop)) {
            commitEdit(prior);
            return;
        }
        history.record(prior, null);
        assignSelection(nodes, null);
        documentChanged(true);
        canvas.reveal(selected);
        message(swap ? "Swapped two cells" : nodes.size() == 1 ? "Moved " + describe(nodes.get(0)) : "Moved " + nodes.size() + " widgets");
    }

    void commitEdit(EditorHistory.State before) {
        if (!before.json().equals(document.toJsonString())) history.record(before, null);
        history.breakMerge();
    }

    void restoreState(EditorHistory.State before, boolean wasDirty) {
        restore(before);
        dirty = wasDirty;
    }

    private boolean cancelDrag() {
        boolean cancelled = canvas.cancelDrag();
        ActiveDrag active = activeDrag;
        if (active != null) {
            cancelled = true;
            activeDrag = null;
            if (tree != null) tree.cancelRowDrag();
            if (palette != null) palette.cancelRowDrag();
            if (active.before != null) restoreState(active.before, active.wasDirty);
        }
        if (cancelled) message("Drag cancelled");
        return cancelled;
    }

    @Override
    public void tick() {
        super.tick();
        if (propertiesStale) {
            propertiesStale = false;
            refreshProperties();
        }
        ActiveDrag active = activeDrag;
        if (active != null && tree != null && tree.scrollNearEdge(tree.fromScreenX(active.lastX), tree.fromScreenY(active.lastY))) {
            dragMoved(active.lastX, active.lastY);
        }
    }

    public static String describe(UiNode node) {
        WidgetType<?> type = WidgetTypes.get(node.type());
        StringBuilder out = new StringBuilder(type != null ? type.displayName() : node.type());
        if (node.id() != null) out.append(" #").append(node.id());
        for (String key : List.of("text", "label", "title")) {
            Object value = node.props().get(key);
            if (value != null && !PropertySpec.asString(value).isEmpty()) {
                String text = PropertySpec.asString(value);
                out.append(" \"").append(text.length() > 14 ? text.substring(0, 13) + "..." : text).append('"');
                break;
            }
        }
        return out.toString();
    }

    private Component statusText() {
        StringBuilder out = new StringBuilder(layoutId == null ? "Unsaved layout" : layoutId.toString());
        if (dirty) out.append(" *");
        if (canvas.zoom() != 1f) out.append("   ").append(Math.round(canvas.zoom() * 100)).append('%');
        if (!message.getString().isEmpty()) {
            out.append("   ").append(message.getString());
        } else {
            Path target = file != null ? file : layoutId != null ? LayoutFiles.saveTarget(layoutId) : null;
            if (target != null) out.append("   ").append(LayoutFiles.describe(target));
        }
        return Component.literal(out.toString());
    }

    private void message(String text) {
        message = Component.literal(text);
    }

    void refreshTree() {
        treeRows.clear();
        addRows(document.root(), 0);
        syncTreeSelection();
    }

    private void addRows(UiNode node, int depth) {
        treeRows.add(new TreeRow(node, depth));
        for (UiNode child : node.children()) addRows(child, depth + 1);
    }

    private void syncTreeSelection() {
        if (tree == null) return;
        for (TreeRow row : treeRows) {
            if (row.node() == selected) {
                tree.selectItem(row, false);
                tree.revealSelection();
                return;
            }
        }
        tree.clearSelection();
    }

    void refreshProperties() {
        if (properties == null) return;
        int offset = properties.offset();
        properties.clear();
        properties.add(PropertyEditor.build(this, selected), LayoutData.create().fill(true));
        properties.layoutNow();
        properties.setOffset(offset);
    }

    private void selectOnly(@Nullable UiNode node) {
        selected = node;
        targetCell = null;
        selection.clear();
        if (node != null) selection.add(node);
    }

    void select(@Nullable UiNode node) {
        history.breakMerge();
        if (node == selected && selection.size() <= 1) {
            syncTreeSelection();
            return;
        }
        selectOnly(node);
        if (node != null) canvas.reveal(node);
        selectionChanged();
    }

    void selectForMenu(UiNode node) {
        if (!selection.contains(node)) select(node);
    }

    void toggleSelect(UiNode node) {
        if (!selection.contains(node)) {
            addSelect(node);
            return;
        }
        if (selection.size() == 1) return;
        history.breakMerge();
        selection.remove(node);
        if (selected == node) selected = selection.getLast();
        selectionChanged();
    }

    void addSelect(UiNode node) {
        if (node == document.root()) return;
        history.breakMerge();
        selection.remove(document.root());
        selection.add(node);
        selected = node;
        selectionChanged();
    }

    void selectGroup(Collection<UiNode> nodes, @Nullable UiNode primary) {
        if (nodes.isEmpty()) return;
        history.breakMerge();
        assignSelection(nodes, primary);
        selectionChanged();
    }

    private void assignSelection(Collection<UiNode> nodes, @Nullable UiNode primary) {
        targetCell = null;
        selection.clear();
        selection.addAll(nodes);
        selected = primary != null && selection.contains(primary) ? primary : selection.getLast();
    }

    private void selectionChanged() {
        syncTreeSelection();
        refreshProperties();
    }

    private void selectAll() {
        List<UiNode> nodes = EditorRules.siblingsOf(document.root(), selected);
        if (nodes.isEmpty()) {
            message("Nothing to select");
            return;
        }
        selectGroup(nodes, selected);
        message("Selected " + nodes.size() + (nodes.size() == 1 ? " widget" : " widgets"));
    }

    private boolean canEditSelected() {
        return selected != null && selected != document.root();
    }

    EditorHistory.State state() {
        UiNode root = document.root();
        List<List<Integer>> group = new ArrayList<>();
        for (UiNode node : selection) {
            if (node != selected) group.add(EditorRules.pathOf(root, node));
        }
        return new EditorHistory.State(document.toJsonString(), selected == null ? List.of() : EditorRules.pathOf(root, selected), group);
    }

    void recordUndo(@Nullable String key) {
        history.record(state(), key);
    }

    void historyBreak() {
        history.breakMerge();
    }

    void documentChanged(boolean structure) {
        dirty = true;
        message = Component.empty();
        canvas.rebuild();
        if (structure) {
            refreshTree();
            refreshProperties();
        }
    }

    void editDocument(String key, Runnable change) {
        recordUndo("document:" + key);
        change.run();
        documentChanged(false);
    }

    void editNode(UiNode node, String key, Runnable change, boolean treeLabel) {
        recordUndo(System.identityHashCode(node) + ":" + key);
        change.run();
        documentChanged(false);
        if (treeLabel) refreshTree();
    }

    void setValue(UiNode node, PropertySpec<?> spec, @Nullable Object value, boolean layout) {
        Object stored = PropertyEditor.isDefault(spec, value) ? null : value;
        editNode(node, (layout ? "layout:" : "prop:") + spec.name(), () -> {
            if (layout) node.layout(spec.name(), stored);
            else node.prop(spec.name(), stored);
        }, !layout && SEEDED.contains(spec.name()));
        if (!layout && spec.name().equals("layout")) propertiesStale = true;
    }

    private void restore(EditorHistory.State state) {
        document = UiDocument.fromJsonString(state.json());
        selectOnly(EditorRules.atPath(document.root(), state.selection()));
        for (List<Integer> path : state.group()) {
            UiNode node = EditorRules.atPath(document.root(), path);
            if (node != null) selection.add(node);
        }
        dirty = true;
        canvas.rebuild();
        refreshTree();
        refreshProperties();
    }

    private void undo() {
        EditorHistory.State previous = history.undo(state());
        if (previous == null) {
            message("Nothing to undo");
            return;
        }
        restore(previous);
    }

    private void redo() {
        EditorHistory.State next = history.redo(state());
        if (next == null) {
            message("Nothing to redo");
            return;
        }
        restore(next);
    }

    private UiNode newNode(WidgetType<?> type) {
        UiNode node = new UiNode(type.name());
        for (PropertySpec<?> spec : type.properties()) {
            Object def = spec.defaultValue();
            if (SEEDED.contains(spec.name()) && def != null && !PropertySpec.asString(def).isEmpty()) node.prop(spec.name(), def);
        }
        if (EditorRules.NAMED_CATEGORIES.contains(type.category())) node.id(EditorRules.uniqueId(document.root(), type.name()));
        return node;
    }

    @Nullable
    private InsertPoint insertPoint(@Nullable UiNode container) {
        UiNode root = document.root();
        if (container != null) return new InsertPoint(container, container.children().size());
        if (targetCell != null) return new InsertPoint(targetCell.table(), targetCell.table().children().size());
        if (selected != null && !isGroup() && EditorRules.isContainer(selected)) return new InsertPoint(selected, selected.children().size());
        UiNode parent = selected == null || selected == root ? null : root.parentOf(selected);
        if (parent != null) return new InsertPoint(parent, parent.children().indexOf(selected) + 1);
        return EditorRules.isContainer(root) ? new InsertPoint(root, root.children().size()) : null;
    }

    void insert(UiNode node, @Nullable UiNode container) {
        insertAll(List.of(node), container, false);
    }

    private void insertAll(List<UiNode> nodes, @Nullable UiNode container, boolean newIds) {
        InsertPoint point = insertPoint(container);
        if (point == null) {
            message("The root widget cannot hold children");
            return;
        }
        recordUndo(null);
        CellTarget cell = targetCell != null && targetCell.table() == point.parent() ? targetCell : null;
        int index = point.index();
        for (UiNode node : nodes) {
            if (newIds) {
                reId(node);
                EditorRules.clearCell(node);
            }
            EditorRules.prepare(node, point.parent());
            point.parent().children().add(index++, node);
        }
        if (cell != null) EditorRules.placeInCells(cell.table(), nodes, cell.column(), cell.row());
        assignSelection(nodes, null);
        documentChanged(true);
        canvas.reveal(selected);
        message(nodes.size() == 1 ? "Added " + describe(nodes.get(0)) : "Added " + nodes.size() + " widgets");
    }

    private void insertTablePrompt(@Nullable UiNode container, @Nullable EditorRules.Drop drop) {
        DialogWindow dialog = new DialogWindow(Component.literal("Insert table")).width(Math.min(160, width - 20));
        IntField columns = new IntField().range(1, 12);
        columns.setValue(2);
        IntField rows = new IntField().range(1, 24);
        rows.setValue(2);
        dialog.main().add(new FormRows().labelWidth(48).row("Columns", columns).row("Rows", rows), LayoutData.filled());
        dialog.onAccept(() -> insertTable(container, drop, columns.intValue(), rows.intValue()));
        dialog.open(root());
        columns.requestFocus();
    }

    private void insertTable(@Nullable UiNode container, @Nullable EditorRules.Drop drop, int columns, int rows) {
        WidgetType<?> panel = WidgetTypes.get("panel");
        if (panel == null) return;
        UiNode table = newNode(panel).id(EditorRules.uniqueId(document.root(), "table"));
        EditorRules.configureTable(table, columns, rows);
        if (drop != null) applyDrop(List.of(table), drop, null);
        else insert(table, container);
        if (selected == table) setTargetCell(new CellTarget(table, 0, 0));
    }

    @Nullable
    private MenuItem convertItem() {
        if (selected == null || isGroup()) return null;
        String target = EditorRules.convertedWindowType(selected);
        if (target == null) return null;
        return MenuItem.of(Component.literal(target.equals("formwindow") ? "Convert to form window" : "Convert to window"), this::convertSelected);
    }

    private void convertSelected() {
        if (selected == null || isGroup() || EditorRules.convertedWindowType(selected) == null) return;
        recordUndo(null);
        EditorRules.convertWindow(selected);
        documentChanged(true);
        message(selected.type().equals("formwindow") ? "Now a form window: children sit above the Accept and Cancel bar" : "Now a plain window");
    }

    private List<UiNode> cellMembers() {
        List<UiNode> members = new ArrayList<>();
        for (UiNode node : isGroup() ? group() : selected == null ? List.<UiNode>of() : List.of(selected)) {
            if (EditorRules.inCell(document, node)) members.add(node);
        }
        return members;
    }

    private boolean canFillCell() {
        return !cellMembers().isEmpty();
    }

    private boolean fillsCell() {
        List<UiNode> members = cellMembers();
        return !members.isEmpty() && members.stream().allMatch(EditorRules::fillsCell);
    }

    private void toggleFillCell() {
        List<UiNode> members = cellMembers();
        if (members.isEmpty()) {
            message("Select a widget inside a table or grid cell");
            return;
        }
        boolean fill = !fillsCell();
        recordUndo(null);
        for (UiNode node : members) EditorRules.setFillCell(node, fill);
        documentChanged(true);
        message(fill ? "Fills its cell" : "Natural size, Alt+drag a handle to size it in the cell");
    }

    void setFillCell(UiNode node, boolean fill) {
        recordUndo(null);
        EditorRules.setFillCell(node, fill);
        documentChanged(false);
        propertiesStale = true;
    }

    void pickAnchor(UiNode node, String anchor) {
        boolean filled = EditorRules.inCell(document, node) && EditorRules.fillsCell(node);
        editNode(node, "layout:anchor", () -> EditorRules.setAnchor(document, node, anchor), false);
        if (filled) propertiesStale = true;
    }

    void setSpan(UiNode table, UiNode node, int columns, int rows) {
        recordUndo(null);
        EditorRules.setSpan(table, node, columns, rows);
        documentChanged(true);
    }

    private void insertTrack(UiNode table, boolean column, int index) {
        recordUndo(null);
        EditorRules.insertTrack(table, column, index);
        documentChanged(true);
    }

    private void deleteTrack(UiNode table, boolean column, int index) {
        EditorHistory.State before = state();
        int removed = EditorRules.deleteTrack(table, column, index);
        if (removed < 0) return;
        history.record(before, null);
        selectOnly(table);
        documentChanged(true);
        message(removed == 0 ? "Deleted the " + trackName(column) : "Deleted the " + trackName(column) + " and " + removed + (removed == 1 ? " widget" : " widgets"));
    }

    private void setTrackSize(UiNode table, boolean column, int index, String size) {
        recordUndo(null);
        EditorRules.setTrackSize(table, column, index, size);
        documentChanged(true);
    }

    private static String trackName(boolean column) {
        return column ? "column" : "row";
    }

    private MenuItem trackMenu(UiNode table, boolean column, int index) {
        List<MenuItem> items = new ArrayList<>();
        int count = column ? EditorRules.columnCount(table) : EditorRules.rowCount(table);
        items.add(MenuItem.of(Component.literal(column ? "Insert left" : "Insert above"), () -> insertTrack(table, column, index)));
        items.add(MenuItem.of(Component.literal(column ? "Insert right" : "Insert below"), () -> insertTrack(table, column, index + 1)));
        items.add(MenuItem.of(Component.literal("Delete " + trackName(column)), () -> deleteTrack(table, column, index)).enabled(count > 1));
        if (EditorRules.layoutOf(table).equals("table")) {
            String current = EditorRules.trackSize(table, column, index);
            TrackSize.Kind kind = TrackSize.parse(current).kind();
            items.add(MenuItem.separator());
            items.add(MenuItem.of(Component.literal((kind == TrackSize.Kind.AUTO ? "> " : "") + "Fit content"), () -> setTrackSize(table, column, index, "auto")));
            items.add(MenuItem.of(Component.literal((kind == TrackSize.Kind.STAR ? "> " : "") + "Fill space"), () -> setTrackSize(table, column, index, "*")));
            items.add(MenuItem.of(Component.literal((kind == TrackSize.Kind.FIXED ? "> " + current + " pixels..." : "Fixed size...")),
                    () -> Prompt.text(root(), Component.literal("Fixed " + trackName(column) + " size"), Component.literal("Pixels"),
                            kind == TrackSize.Kind.FIXED ? current : "40", PIXELS_VALIDATOR, value -> setTrackSize(table, column, index, value.strip()))));
        }
        return MenuItem.subMenu(Component.literal((column ? "Column " : "Row ") + (index + 1)), items);
    }

    private void delete() {
        if (!canEditSelected()) return;
        List<UiNode> group = group();
        UiNode parent = group.isEmpty() ? null : document.root().parentOf(group.get(0));
        if (parent == null) return;
        recordUndo(null);
        int index = parent.children().indexOf(group.get(0));
        for (UiNode node : group) {
            UiNode owner = document.root().parentOf(node);
            if (owner != null) owner.children().remove(node);
        }
        selectOnly(parent.children().isEmpty() ? parent : parent.children().get(Math.min(index, parent.children().size() - 1)));
        documentChanged(true);
    }

    private void cut() {
        if (!canEditSelected()) return;
        copyNode();
        delete();
        message("Cut to the clipboard");
    }

    private void reId(UiNode node) {
        if (node.id() != null && document.root().findById(node.id()) != null) {
            node.id(EditorRules.uniqueId(document.root(), node.id().replaceAll("\\d+$", "")));
        }
        for (UiNode child : node.children()) reId(child);
    }

    private void duplicate() {
        if (!canEditSelected()) return;
        List<UiNode> group = group();
        if (group.isEmpty()) return;
        recordUndo(null);
        List<UiNode> copies = new ArrayList<>();
        for (UiNode node : group) {
            UiNode parent = document.root().parentOf(node);
            if (parent == null) continue;
            UiNode copy = node.copy();
            reId(copy);
            EditorRules.clearCell(copy);
            if (EditorRules.layoutOf(parent).equals("absolute")) {
                copy.prop("x", PropertySpec.asInt(copy.prop("x")) + 8).prop("y", PropertySpec.asInt(copy.prop("y")) + 8);
            }
            parent.children().add(parent.children().indexOf(node) + 1, copy);
            copies.add(copy);
        }
        assignSelection(copies, null);
        documentChanged(true);
    }

    private void moveSelected(int delta) {
        if (!canEditSelected()) return;
        EditorHistory.State before = state();
        if (!EditorRules.shiftAmongSiblings(document.root(), group(), delta)) return;
        history.record(before, null);
        documentChanged(true);
    }

    private void wrapInPanel() {
        if (!canEditSelected() || isGroup()) return;
        UiNode parent = document.root().parentOf(selected);
        if (parent == null) return;
        recordUndo(null);
        UiNode wrapper = new UiNode("panel").prop("layout", "vertical").prop("gap", 2);
        wrapper.layout().putAll(selected.layout());
        selected.layout().clear();
        for (String key : List.of("x", "y", "w", "h")) {
            Object value = selected.props().remove(key);
            if (value != null) wrapper.prop(key, value);
        }
        parent.children().set(parent.children().indexOf(selected), wrapper);
        wrapper.child(selected);
        selected.layout("fill", true);
        selectOnly(wrapper);
        documentChanged(true);
    }

    private void selectParent() {
        if (selected == null) return;
        UiNode parent = document.root().parentOf(selected);
        if (parent != null) select(parent);
    }

    private void copyNode() {
        if (selected == null) return;
        List<UiNode> nodes = isGroup() ? group() : List.of(selected);
        Minecraft.getInstance().keyboardHandler.setClipboard(EditorRules.nodesToJson(nodes).toString());
        message(nodes.size() == 1 ? "Copied " + describe(nodes.get(0)) : "Copied " + nodes.size() + " widgets");
    }

    private void pasteNode() {
        List<UiNode> nodes = nodesFromClipboard();
        if (nodes.isEmpty()) {
            message("The clipboard does not hold a widget");
            return;
        }
        insertAll(nodes, null, true);
    }

    private static List<UiNode> nodesFromClipboard() {
        try {
            return EditorRules.nodesFromJson(JsonParser.parseString(Minecraft.getInstance().keyboardHandler.getClipboard()));
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private void copyDocument() {
        Minecraft.getInstance().keyboardHandler.setClipboard(document.toJsonString());
        message("Copied the layout JSON");
    }

    private void pasteDocument() {
        UiDocument pasted;
        try {
            pasted = UiDocument.fromJsonString(Minecraft.getInstance().keyboardHandler.getClipboard());
        } catch (RuntimeException e) {
            message("The clipboard does not hold a layout");
            return;
        }
        replaceDocument(pasted, "Pasted the layout from the clipboard");
    }

    public void replaceDocument(UiDocument replacement, String note) {
        recordUndo(null);
        document = replacement;
        selectOnly(document.root());
        documentChanged(true);
        message(note);
    }

    void openNodeMenu(@Nullable UiNode node, @Nullable Widget anchor, int offsetX, int offsetY) {
        openNodeMenu(node, anchor, offsetX, offsetY, null, null);
    }

    void openNodeMenu(@Nullable UiNode node, @Nullable Widget anchor, int offsetX, int offsetY, @Nullable UiNode table, int @Nullable [] cell) {
        List<MenuItem> items = new ArrayList<>();
        UiNode target = node != null ? node : document.root();
        items.add(MenuItem.title(Component.literal(isGroup() ? selection.size() + " widgets" : describe(target))));
        if (!isGroup() && EditorRules.isContainer(target)) items.add(MenuItem.subMenu(Component.literal("Add child"), insertItems(target)));
        if (table != null && cell != null) {
            items.add(trackMenu(table, true, cell[0]));
            items.add(trackMenu(table, false, cell[1]));
            items.add(MenuItem.separator());
        }
        boolean editable = target != document.root();
        items.add(MenuItem.of(Component.literal("Duplicate"), this::duplicate).enabled(editable));
        items.add(MenuItem.of(Component.literal("Delete"), this::delete).enabled(editable));
        items.add(MenuItem.separator());
        items.add(MenuItem.of(Component.literal("Move up"), () -> moveSelected(-1)).enabled(editable));
        items.add(MenuItem.of(Component.literal("Move down"), () -> moveSelected(1)).enabled(editable));
        if (canFillCell()) items.add(MenuItem.of(Component.literal((fillsCell() ? "> " : "") + "Fill cell  F"), this::toggleFillCell));
        items.add(MenuItem.of(Component.literal("Wrap in panel"), this::wrapInPanel).enabled(editable && !isGroup()));
        MenuItem convert = convertItem();
        if (convert != null) items.add(convert);
        items.add(MenuItem.of(Component.literal("Select parent"), this::selectParent).enabled(editable));
        items.add(MenuItem.of(Component.literal("Select all"), this::selectAll));
        if (canArrange()) items.add(MenuItem.subMenu(Component.literal("Arrange"), arrangeItems()));
        items.add(MenuItem.separator());
        items.add(MenuItem.of(Component.literal("Cut"), this::cut).enabled(editable));
        items.add(MenuItem.of(Component.literal("Copy"), this::copyNode));
        items.add(MenuItem.of(Component.literal("Paste"), this::pasteNode));
        if (anchor != null) {
            root().openContextMenu(items, anchor, offsetX, offsetY);
        } else {
            root().openContextMenu(items);
        }
    }

    private void togglePreview() {
        canvas.setPreviewing(!canvas.isPreviewing());
        canvas.rebuild();
        message(canvas.isPreviewing() ? "Preview: widgets take input, press P or Esc to go back" : "Editing");
    }

    private void confirmDiscard(Runnable action) {
        if (!dirty) {
            action.run();
            return;
        }
        Confirm.ask(root(), Component.literal("Discard changes?"), Component.literal("This layout has unsaved changes."), action);
    }

    private void load(@Nullable ResourceLocation id, UiDocument doc) {
        document = doc;
        layoutId = id;
        file = null;
        dirty = false;
        selectOnly(doc.root());
        history.clear();
        canvas.resetView();
        canvas.rebuild();
        refreshTree();
        refreshProperties();
    }

    private static final Validator<String> ID_VALIDATOR = Validator.of(
            s -> s.contains(":") && ResourceLocation.tryParse(s.strip()) != null,
            Component.literal("Use namespace:path, for example mymod:settings"));

    private void newLayout() {
        confirmDiscard(() -> Prompt.text(root(), Component.literal("New layout"), Component.literal("Id"),
                layoutId == null ? BBLib.MOD_ID + ":" : layoutId.getNamespace() + ":", ID_VALIDATOR, value -> {
                    ResourceLocation id = ResourceLocation.parse(value.strip());
                    load(id, UiDocument.blank(id.getPath()));
                    message("New layout " + id);
                }));
    }

    private void openPrompt() {
        List<ResourceLocation> ids = new ArrayList<>(UiLayouts.ids());
        if (ids.isEmpty()) {
            message("No layouts found in resource packs or config/bblib/ui");
            return;
        }
        confirmDiscard(() -> Prompt.choose(root(), Component.literal("Open layout"), ids, id -> Component.literal(id.toString()), layoutId, id -> {
            UiDocument doc = UiLayouts.get(id);
            if (doc == null) {
                message("Could not read " + id);
                return;
            }
            load(id, doc);
            message("Opened " + id);
        }));
    }

    private void reload() {
        if (layoutId == null) return;
        ResourceLocation id = layoutId;
        confirmDiscard(() -> {
            Path target = file != null ? file : LayoutFiles.saveTarget(id);
            UiDocument doc = null;
            if (Files.isRegularFile(target)) {
                try {
                    doc = UiLayouts.read(target);
                } catch (IOException | RuntimeException e) {
                    message("Could not read " + LayoutFiles.describe(target) + ": " + e.getMessage());
                    return;
                }
            }
            if (doc == null) doc = UiLayouts.get(id);
            if (doc == null) {
                message("Nothing saved for " + id + " yet");
                return;
            }
            Path keep = file;
            load(id, doc);
            file = keep;
            message("Reloaded " + id);
        });
    }

    private void save() {
        if (layoutId == null) {
            saveAs();
            return;
        }
        writeTo(layoutId, file != null ? file : LayoutFiles.saveTarget(layoutId));
    }

    private void saveAs() {
        String initial = layoutId != null ? layoutId.toString() : BBLib.MOD_ID + ":" + JavaExporter.identifier(document.name()).toLowerCase();
        Prompt.text(root(), Component.literal("Save layout as"), Component.literal("Id"), initial, ID_VALIDATOR, value -> {
            ResourceLocation id = ResourceLocation.parse(value.strip());
            writeTo(id, LayoutFiles.saveTarget(id));
        });
    }

    private void writeTo(ResourceLocation id, Path target) {
        try {
            UiLayouts.write(target, document);
        } catch (IOException e) {
            BBLib.LOGGER.error("Could not save UI layout to {}", target, e);
            Toasts.error(Component.literal("Save failed"), Component.literal(e.getMessage() == null ? target.toString() : e.getMessage()));
            message("Save failed: " + e.getMessage());
            return;
        }
        layoutId = id;
        file = target;
        dirty = false;
        if (LayoutFiles.isSourceFile(target)) UiLayouts.update(id, document.copy());
        message("Saved to " + LayoutFiles.describe(target));
    }

    private void importFromFigma() {
        FigmaClient.Settings settings = FigmaClient.loadSettings();
        DialogWindow dialog = new DialogWindow(Component.literal("Import from Figma")).width(Math.min(320, width - 20));
        TextField link = new TextField().maxLength(512).hint(Component.literal("Copy link to selection"));
        link.setValue(settings.lastLink());
        TextField token = new TextField().maxLength(256)
                .hint(Component.literal(FigmaClient.hasEnvironmentToken() ? "Using " + FigmaClient.TOKEN_ENV : "Personal access token"));
        token.setValue(settings.token());
        IntField scale = new IntField().range(1, 8);
        scale.setValue(settings.scale());
        scale.tooltip(Component.literal("Figma pixels per GUI pixel"));
        dialog.main().add(new FormRows().labelWidth(36).row("Link", link).row("Token", token).row("Scale", scale), LayoutData.filled());
        dialog.onAccept(() -> startFigmaImport(link.value(), token.value(), scale.intValue()));
        dialog.open(root());
        link.requestFocus();
    }

    private void reimportFromFigma() {
        FigmaClient.Settings settings = FigmaClient.loadSettings();
        if (settings.lastLink().isBlank()) {
            importFromFigma();
            return;
        }
        startFigmaImport(settings.lastLink(), settings.token(), settings.scale());
    }

    private void startFigmaImport(String linkText, String tokenText, int scale) {
        FigmaClient.Link link = FigmaClient.parseLink(linkText);
        if (link == null) {
            message("That is not a Figma file or frame link");
            return;
        }
        try {
            FigmaClient.saveSettings(new FigmaClient.Settings(tokenText.strip(), linkText.strip(), scale));
        } catch (IOException e) {
            BBLib.LOGGER.warn("Could not save Figma settings to {}", FigmaClient.settingsFile(), e);
        }
        message("Importing from Figma...");
        FigmaClient.importFrame(link, FigmaClient.effectiveToken(tokenText), scale).whenComplete((doc, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) {
                String reason = FigmaClient.describe(error);
                message("Figma import failed: " + reason);
                Toasts.error(Component.literal("Figma import failed"), Component.literal(reason));
                return;
            }
            replaceDocument(doc, "Imported " + doc.name() + " from Figma");
        }));
    }

    private void exportJava() {
        String code = JavaExporter.export(document);
        Minecraft.getInstance().keyboardHandler.setClipboard(code);
        if (layoutId == null) {
            message("Copied the Java to the clipboard");
            return;
        }
        Path target = LayoutFiles.exportFile(layoutId);
        try {
            Files.createDirectories(target.getParent());
            Files.writeString(target, code, StandardCharsets.UTF_8);
            message("Copied the Java to the clipboard and wrote " + LayoutFiles.describe(target));
        } catch (IOException e) {
            message("Copied the Java to the clipboard; writing " + LayoutFiles.describe(target) + " failed");
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE && cancelDrag()) return true;
        if (canvas.isDragging() || activeDrag != null) return true;
        if (shortcut(keyCode)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean shortcut(int key) {
        if (!root().layers().isEmpty()) return false;
        if (key == GLFW.GLFW_KEY_F7 && !canvas.isPreviewing()) {
            UiInspector.toggle();
            return true;
        }
        Widget focused = root().focused();
        boolean typing = focused instanceof TextField || focused instanceof TextArea;
        boolean ctrl = Modifiers.ctrl();
        if (ctrl && key == InputConstants.KEY_S) {
            save();
            return true;
        }
        if (typing) return false;
        if (ctrl) {
            switch (key) {
                case InputConstants.KEY_Z -> {
                    if (Modifiers.shift()) redo();
                    else undo();
                }
                case InputConstants.KEY_Y -> redo();
                case InputConstants.KEY_A -> {
                    if (canvas.isPreviewing()) return false;
                    selectAll();
                }
                case InputConstants.KEY_X -> {
                    if (canvas.isPreviewing()) return false;
                    cut();
                }
                case InputConstants.KEY_C -> copyNode();
                case InputConstants.KEY_V -> pasteNode();
                case InputConstants.KEY_D -> duplicate();
                case InputConstants.KEY_N -> newLayout();
                case InputConstants.KEY_O -> openPrompt();
                case InputConstants.KEY_EQUALS, GLFW.GLFW_KEY_KP_ADD -> canvas.setZoom(canvas.zoom() + 0.25f);
                case InputConstants.KEY_MINUS, GLFW.GLFW_KEY_KP_SUBTRACT -> canvas.setZoom(canvas.zoom() - 0.25f);
                case InputConstants.KEY_0 -> canvas.resetView();
                default -> {
                    return false;
                }
            }
            return true;
        }
        if (Modifiers.alt() && (key == InputConstants.KEY_UP || key == InputConstants.KEY_DOWN)) {
            moveSelected(key == InputConstants.KEY_UP ? -1 : 1);
            return true;
        }
        if (key == InputConstants.KEY_DELETE && !canvas.isPreviewing()) {
            delete();
            return true;
        }
        if (key == InputConstants.KEY_F && !canvas.isPreviewing()) {
            toggleFillCell();
            return true;
        }
        if (key == InputConstants.KEY_P && (!canvas.isPreviewing() || focused == null || !isInside(focused, canvas))) {
            togglePreview();
            return true;
        }
        return false;
    }

    private static boolean isInside(Widget widget, Widget ancestor) {
        for (Widget w = widget; w != null; w = w.parent()) {
            if (w == ancestor) return true;
        }
        return false;
    }

    @Override
    protected void onEscape() {
        if (canvas.isPreviewing()) {
            togglePreview();
            return;
        }
        confirmDiscard(this::onClose);
    }
}
