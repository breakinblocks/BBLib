package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.Overflow;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.doc.BuiltUi;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiLayouts;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.layout.CellLayout;
import com.breakinblocks.bblib.ui.layout.TableLayout;
import com.breakinblocks.bblib.ui.layout.TrackSize;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.Modifiers;
import com.breakinblocks.bblib.ui.util.MouseButtons;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.ScrollPanel;
import com.breakinblocks.bblib.ui.widget.TabPanel;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

public class EditorCanvas extends Panel {
    private static final int HANDLE = 4;
    private static final int GRID = 4;
    private static final float MIN_ZOOM = 0.5f;
    private static final float MAX_ZOOM = 4f;
    private static final int EMPTY_TRACK = 16;
    private static final int GUIDE_TOLERANCE = 3;

    private enum Mode {
        MOVE, RESIZE, PAN, MARQUEE, DROP, SPAN, TRACK
    }

    private record Member(UiNode node, int x, int y) {
    }

    private record TrackLine(UiNode table, boolean column, int index) {
    }

    private static final class Drag {
        final Mode mode;
        @Nullable
        final UiNode node;
        final int hx;
        final int hy;
        final double startX;
        final double startY;
        final int x;
        final int y;
        final int w;
        final int h;
        final double scale;
        List<Member> members = List.of();
        List<UiNode> moving = List.of();
        double grabX;
        double grabY;
        @Nullable
        EditorHistory.State before;
        boolean wasDirty;
        @Nullable
        UiNode collapseTo;
        double currentX;
        double currentY;
        boolean started;
        @Nullable
        TrackLine line;
        List<String> trackSizes = List.of();
        int[] measured = new int[0];
        @Nullable
        UiNode guideParent;
        Rect box = Rect.EMPTY;
        Set<Integer> targetsX = Set.of();
        Set<Integer> targetsY = Set.of();
        List<Integer> guidesX = List.of();
        List<Integer> guidesY = List.of();

        Drag(Mode mode, @Nullable UiNode node, int hx, int hy, double startX, double startY, int x, int y, int w, int h, double scale) {
            this.mode = mode;
            this.node = node;
            this.hx = hx;
            this.hy = hy;
            this.startX = startX;
            this.startY = startY;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.scale = scale;
        }
    }

    private final UiEditorScreen editor;
    @Nullable
    private BuiltUi ui;
    @Nullable
    private Widget preview;
    @Nullable
    private UiNode hoverNode;
    @Nullable
    private Drag drag;
    private boolean previewing;
    private boolean grid = true;
    private int panX = 12;
    private int panY = 12;
    private double mouseX = -1;
    private double mouseY = -1;
    private boolean fitPending = true;

    EditorCanvas(UiEditorScreen editor) {
        this.editor = editor;
        chrome(Chrome.INSET);
        clip(true);
        overflowWarnings(false);
        focusable(true);
    }

    public boolean isPreviewing() {
        return previewing;
    }

    public void setPreviewing(boolean previewing) {
        this.previewing = previewing;
        drag = null;
        clearHover();
    }

    public boolean showsGrid() {
        return grid;
    }

    public void setGrid(boolean grid) {
        this.grid = grid;
    }

    public float zoom() {
        return scale();
    }

    public void setZoom(float zoom) {
        scale(Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom)));
    }

    public void resetView() {
        fitPending = true;
    }

    @Override
    protected void beforeRender(UiGraphics g) {
        super.beforeRender(g);
        if (fitPending) fitView();
    }

    private void fitView() {
        Rect content = contentRect();
        if (content.w() <= 24 || content.h() <= 24 || preview == null) return;
        fitPending = false;
        int w = Math.max(1, preview.width());
        int h = Math.max(1, preview.height());
        float zoom = Math.min(1f, Math.min((content.w() - 24) / (float) w, (content.h() - 24) / (float) h));
        setZoom((float) Math.floor(zoom * 4) / 4f);
        panX = Math.max(12, Math.round((content.w() / scale() - w) / 2));
        panY = 12;
        preview.setPos(panX, panY);
    }

    @Nullable
    public BuiltUi built() {
        return ui;
    }

    public void rebuild() {
        Map<List<Integer>, Integer> tabs = new HashMap<>();
        Map<List<Integer>, Integer> scrolls = new HashMap<>();
        if (ui != null) {
            walk(ui.document().root(), new ArrayList<>(), (path, node) -> {
                Widget widget = ui.widgetOf(node);
                if (widget instanceof TabPanel tabPanel) tabs.put(List.copyOf(path), tabPanel.selectedIndex());
                if (ui.contentOf(node) instanceof ScrollPanel scroll) scrolls.put(List.copyOf(path), scroll.offset());
            });
        }
        clear();
        UiDocument doc = editor.document();
        try {
            ui = UiLayouts.build(doc);
            preview = ui.root();
            preview.forEachDescendant(widget -> {
                if (widget instanceof Panel panel && panel.layoutStrategy() instanceof TableLayout table) {
                    table.emptyTrackSize(previewing ? 0 : EMPTY_TRACK);
                }
            });
        } catch (RuntimeException e) {
            BBLib.LOGGER.error("Could not build UI layout {}", doc.name(), e);
            ui = null;
            preview = new Label(Component.literal("Build failed: " + e.getMessage())).colorToken(ColorToken.NEGATIVE);
        }
        if (ui != null && !EditorRules.sizesByProps(doc, doc.root())) preview.setSize(doc.width(), doc.height());
        preview.setPos(panX, panY);
        add(preview);
        layoutNow();
        if (ui != null) {
            BuiltUi built = ui;
            walk(doc.root(), new ArrayList<>(), (path, node) -> {
                Widget widget = built.widgetOf(node);
                Integer tab = tabs.get(path);
                if (tab != null && widget instanceof TabPanel tabPanel && tab < tabPanel.tabs().size()) tabPanel.select(tab);
                Integer offset = scrolls.get(path);
                if (offset != null && built.contentOf(node) instanceof ScrollPanel scroll) scroll.setOffset(offset);
            });
        }
        if (hoverNode != null && !EditorRules.contains(doc.root(), hoverNode)) hoverNode = null;
    }

    private static void walk(UiNode node, List<Integer> path, BiConsumer<List<Integer>, UiNode> visitor) {
        visitor.accept(path, node);
        for (int i = 0; i < node.children().size(); i++) {
            path.add(i);
            walk(node.children().get(i), path, visitor);
            path.remove(path.size() - 1);
        }
    }

    public void reveal(UiNode node) {
        if (ui == null) return;
        UiNode root = editor.document().root();
        UiNode child = node;
        UiNode parent = root.parentOf(child);
        while (parent != null) {
            if (ui.widgetOf(parent) instanceof TabPanel tabs) {
                int index = parent.children().indexOf(child);
                if (index >= 0 && index < tabs.tabs().size() && tabs.selectedIndex() != index) tabs.select(index);
            }
            child = parent;
            parent = root.parentOf(child);
        }
        layoutNow();
    }

    @Nullable
    public Rect rectOf(UiNode node) {
        if (ui == null) return null;
        Widget widget = ui.widgetOf(node);
        if (widget == null) return null;
        for (Widget w = widget; w != null && w != this; w = w.parent()) {
            if (!w.isVisible()) return null;
        }
        Rect s = widget.screenRect();
        return new Rect(s.x() - screenX(), s.y() - screenY(), s.w(), s.h());
    }

    @Nullable
    public UiNode nodeAt(double lx, double ly) {
        if (ui == null || !contentRect().contains(lx, ly)) return null;
        Widget hit = deepestHit(lx, ly);
        for (Widget w = hit; w != null && w != this; w = w.parent()) {
            UiNode node = ui.nodeOf(w);
            if (node != null) return node;
        }
        return null;
    }

    private double scaleFor(UiNode node) {
        if (ui == null) return scale();
        Widget widget = ui.widgetOf(node);
        if (widget == null) return scale();
        return widget.screenScale() / Math.max(0.0001, screenScale());
    }

    private List<int[]> handles(UiNode node) {
        UiDocument doc = editor.document();
        boolean w = EditorRules.canResizeWidth(doc, node);
        boolean h = EditorRules.canResizeHeight(doc, node);
        List<int[]> out = new ArrayList<>();
        if (EditorRules.resizesFromAnyEdge(doc, node)) {
            for (int hy = -1; hy <= 1; hy++) {
                for (int hx = -1; hx <= 1; hx++) {
                    if (hx == 0 && hy == 0) continue;
                    if (hx != 0 && !w || hy != 0 && !h) continue;
                    out.add(new int[]{hx, hy});
                }
            }
            return out;
        }
        if (w) out.add(new int[]{1, 0});
        if (h) out.add(new int[]{0, 1});
        if (w && h) out.add(new int[]{1, 1});
        return out;
    }

    private static Rect handleRect(Rect r, int hx, int hy) {
        int x = hx < 0 ? r.x() - HANDLE / 2 : hx > 0 ? r.right() - HANDLE / 2 : r.centerX() - HANDLE / 2;
        int y = hy < 0 ? r.y() - HANDLE / 2 : hy > 0 ? r.bottom() - HANDLE / 2 : r.centerY() - HANDLE / 2;
        return new Rect(x, y, HANDLE, HANDLE);
    }

    @Nullable
    private int[] handleAt(UiNode node, double lx, double ly) {
        Rect r = rectOf(node);
        if (r == null) return null;
        for (int[] handle : handles(node)) {
            if (handleRect(r, handle[0], handle[1]).grow(1).contains(lx, ly)) return handle;
        }
        return null;
    }

    @Nullable
    private Panel cellPanel(UiNode table) {
        if (ui == null) return null;
        Panel panel = ui.contentOf(table);
        return panel != null && panel.layoutStrategy() instanceof CellLayout ? panel : null;
    }

    private static CellLayout.Tracks tracksOf(Panel panel) {
        Size content = panel.contentSize();
        return ((CellLayout) panel.layoutStrategy()).tracks(panel, new Rect(0, 0, content.w(), content.h()));
    }

    @Nullable
    private Rect cellRect(UiNode table, int column, int row, int columns, int rows) {
        Panel panel = cellPanel(table);
        if (panel == null || rectOf(table) == null) return null;
        CellLayout.Tracks tracks = tracksOf(panel);
        if (column < 0 || row < 0 || column >= tracks.columnCount() || row >= tracks.rowCount()) return null;
        Rect cell = tracks.cell(column, row, Math.min(columns, tracks.columnCount() - column), Math.min(rows, tracks.rowCount() - row));
        int left = (int) Math.round(panel.toScreenX(panel.childToLocalX(cell.x()))) - screenX();
        int top = (int) Math.round(panel.toScreenY(panel.childToLocalY(cell.y()))) - screenY();
        int right = (int) Math.round(panel.toScreenX(panel.childToLocalX(cell.right()))) - screenX();
        int bottom = (int) Math.round(panel.toScreenY(panel.childToLocalY(cell.bottom()))) - screenY();
        return new Rect(left, top, right - left, bottom - top);
    }

    private int[] tracksAt(UiNode table, double lx, double ly) {
        Panel panel = cellPanel(table);
        if (panel == null || rectOf(table) == null) return new int[]{-1, -1};
        CellLayout.Tracks tracks = tracksOf(panel);
        double childX = panel.toChildX(panel.fromScreenX(lx + screenX()));
        double childY = panel.toChildY(panel.fromScreenY(ly + screenY()));
        return new int[]{tracks.columnAt(childX), tracks.rowAt(childY)};
    }

    @Nullable
    private int[] cellAt(UiNode table, double lx, double ly) {
        int[] hit = tracksAt(table, lx, ly);
        return hit[0] < 0 || hit[1] < 0 ? null : hit;
    }

    @Nullable
    private UiEditorScreen.CellTarget emptyCellAt(@Nullable UiNode node, double lx, double ly) {
        if (node == null || !EditorRules.isCellContainer(node)) return null;
        int[] cell = cellAt(node, lx, ly);
        if (cell == null || EditorRules.occupant(node, cell[0], cell[1]) != null) return null;
        return new UiEditorScreen.CellTarget(node, cell[0], cell[1]);
    }

    @Nullable
    private UiNode cellContainerOf(@Nullable UiNode node) {
        if (node == null) return null;
        if (EditorRules.isCellContainer(node)) return node;
        return cellParentOf(node);
    }

    @Nullable
    private UiNode cellParentOf(UiNode node) {
        UiNode parent = editor.document().root().parentOf(node);
        return parent != null && EditorRules.isCellContainer(parent) ? parent : null;
    }

    private int[] spanTarget(Drag active, UiNode table, UiNode node, CellLayout.Cell from, double lx, double ly) {
        int[] hit = tracksAt(table, lx, ly);
        int columns = active.hx != 0 && hit[0] >= 0 ? Math.max(1, hit[0] - from.column() + 1) : from.columns();
        int rows = active.hy != 0 && hit[1] >= 0 ? Math.max(1, hit[1] - from.row() + 1) : from.rows();
        return EditorRules.clampSpan(table, node, columns, rows);
    }

    @Nullable
    private TrackLine trackLineAt(double lx, double ly) {
        if (!contentRect().contains(lx, ly)) return null;
        TrackLine line = trackLineIn(cellContainerOf(nodeAt(lx, ly)), lx, ly);
        return line != null ? line : trackLineIn(cellContainerOf(editor.selected()), lx, ly);
    }

    @Nullable
    private TrackLine trackLineIn(@Nullable UiNode table, double lx, double ly) {
        if (table == null || !EditorRules.layoutOf(table).equals("table")) return null;
        Panel panel = cellPanel(table);
        if (panel == null || rectOf(table) == null) return null;
        CellLayout.Tracks tracks = tracksOf(panel);
        double x = panel.toChildX(panel.fromScreenX(lx + screenX()));
        double y = panel.toChildY(panel.fromScreenY(ly + screenY()));
        double slack = Math.max(1, 2 / scaleFor(table));
        int acrossRow = tracks.rowAt(y);
        if (acrossRow >= 0) {
            int line = lineAt(table, true, tracks.columnStarts(), tracks.columnSizes(), x, slack);
            if (line >= 0 && !EditorRules.lineCrossesWidget(table, true, line, acrossRow)) return new TrackLine(table, true, line);
        }
        int acrossColumn = tracks.columnAt(x);
        if (acrossColumn >= 0) {
            int line = lineAt(table, false, tracks.rowStarts(), tracks.rowSizes(), y, slack);
            if (line >= 0 && !EditorRules.lineCrossesWidget(table, false, line, acrossColumn)) return new TrackLine(table, false, line);
        }
        return null;
    }

    private static int lineAt(UiNode table, boolean column, int[] starts, int[] sizes, double position, double slack) {
        for (int i = 0; i < starts.length; i++) {
            int end = starts[i] + sizes[i];
            boolean last = i == starts.length - 1;
            int nextStart = last ? end : starts[i + 1];
            if (position < end - slack || position > nextStart + slack) continue;
            boolean fills = TrackSize.parse(EditorRules.trackSize(table, column, i)).kind() == TrackSize.Kind.STAR;
            return last && fills ? -1 : i;
        }
        return -1;
    }

    private void startTrackDrag(TrackLine line, double lx, double ly) {
        Panel panel = cellPanel(line.table());
        if (panel == null) return;
        CellLayout.Tracks tracks = tracksOf(panel);
        drag = new Drag(Mode.TRACK, line.table(), line.column() ? 1 : 0, line.column() ? 0 : 1, lx, ly, 0, 0, 0, 0, scaleFor(line.table()));
        drag.line = line;
        drag.measured = (line.column() ? tracks.columnSizes() : tracks.rowSizes()).clone();
        drag.trackSizes = EditorRules.trackSizes(line.table(), line.column(), drag.measured.length);
        drag.collapseTo = line.table();
    }

    private void paintTrackLine(UiGraphics g, TrackLine line) {
        Panel panel = cellPanel(line.table());
        if (panel == null) return;
        CellLayout.Tracks tracks = tracksOf(panel);
        int count = line.column() ? tracks.columnCount() : tracks.rowCount();
        if (line.index() >= count || tracks.columnCount() == 0 || tracks.rowCount() == 0) return;
        Rect whole = cellRect(line.table(), 0, 0, tracks.columnCount(), tracks.rowCount());
        Rect track = line.column() ? cellRect(line.table(), line.index(), 0, 1, 1) : cellRect(line.table(), 0, line.index(), 1, 1);
        Rect following = line.index() + 1 < count
                ? line.column() ? cellRect(line.table(), line.index() + 1, 0, 1, 1) : cellRect(line.table(), 0, line.index() + 1, 1, 1)
                : null;
        if (whole == null || track == null) return;
        int color = g.color(ColorToken.ACCENT);
        if (line.column()) {
            int x = following == null ? track.right() : (track.right() + following.x()) / 2;
            g.fill(new Rect(x - 1, whole.y(), 2, whole.h()), color);
        } else {
            int y = following == null ? track.bottom() : (track.bottom() + following.y()) / 2;
            g.fill(new Rect(whole.x(), y - 1, whole.w(), 2), color);
        }
    }

    @Nullable
    List<Rect> boundsOf(List<UiNode> nodes) {
        if (ui == null) return null;
        List<Rect> rects = new ArrayList<>();
        for (UiNode node : nodes) {
            Widget widget = ui.widgetOf(node);
            if (widget == null) return null;
            rects.add(widget.bounds());
        }
        return rects;
    }

    @Nullable
    Rect contentAreaOf(UiNode parent) {
        Panel panel = ui == null ? null : ui.contentOf(parent);
        if (panel == null) return null;
        Size content = panel.contentSize();
        return new Rect(0, 0, content.w(), content.h());
    }

    private void prepareGuides(Drag target, List<UiNode> nodes) {
        UiNode parent = nodes.isEmpty() ? null : editor.document().root().parentOf(nodes.get(0));
        Rect area = parent == null ? null : contentAreaOf(parent);
        List<Rect> boxes = boundsOf(nodes);
        if (ui == null || area == null || boxes == null) return;
        List<Rect> others = new ArrayList<>();
        for (UiNode child : parent.children()) {
            Widget widget = ui.widgetOf(child);
            if (!nodes.contains(child) && widget != null && widget.isVisible()) others.add(widget.bounds());
        }
        target.guideParent = parent;
        target.box = EditorRules.union(boxes);
        target.targetsX = EditorRules.guideTargets(others, area, true);
        target.targetsY = EditorRules.guideTargets(others, area, false);
    }

    @Nullable
    private EditorRules.Snap guideSnap(Drag active, boolean horizontal, int start, int size) {
        if (Modifiers.shift()) return null;
        int tolerance = Math.max(1, (int) Math.round(GUIDE_TOLERANCE / active.scale));
        return EditorRules.snapAxis(start, size, horizontal ? active.targetsX : active.targetsY, tolerance);
    }

    private void showGuides(Drag active, boolean horizontal, @Nullable EditorRules.Snap snap) {
        List<Integer> lines = snap == null ? List.of() : snap.lines();
        if (horizontal) active.guidesX = lines;
        else active.guidesY = lines;
    }

    private int movedBy(Drag active, boolean horizontal, int boxStart, int boxSize, int base, int delta) {
        EditorRules.Snap guide = guideSnap(active, horizontal, boxStart + delta, boxSize);
        showGuides(active, horizontal, guide);
        return guide != null ? delta + guide.offset() : snap(base + delta) - base;
    }

    private int resizedTo(Drag active, boolean horizontal, int edge, int base, int delta) {
        return base + movedBy(active, horizontal, edge, 0, base, delta);
    }

    private void paintGuides(UiGraphics g) {
        if (drag == null || !drag.started || drag.guideParent == null || ui == null) return;
        Rect parent = rectOf(drag.guideParent);
        Panel panel = ui.contentOf(drag.guideParent);
        if (parent == null || panel == null) return;
        int color = g.color(ColorToken.POSITIVE);
        for (int x : drag.guidesX) {
            g.vLine((int) Math.round(panel.toScreenX(panel.childToLocalX(x))) - screenX(), parent.y(), parent.bottom(), color);
        }
        for (int y : drag.guidesY) {
            g.hLine(parent.x(), parent.right(), (int) Math.round(panel.toScreenY(panel.childToLocalY(y))) - screenY(), color);
        }
    }

    private void paintCells(UiGraphics g) {
        Set<UiNode> tables = new LinkedHashSet<>();
        UiNode selected = editor.selected();
        UiEditorScreen.CellTarget target = editor.targetCell();
        if (cellContainerOf(selected) != null) tables.add(cellContainerOf(selected));
        if (cellContainerOf(hoverNode) != null) tables.add(cellContainerOf(hoverNode));
        if (target != null) tables.add(target.table());
        if (drag != null && drag.line != null) tables.add(drag.line.table());
        EditorRules.Drop drop = editor.activeDrop();
        if (drop != null && EditorRules.isCellContainer(drop.parent())) tables.add(drop.parent());
        int line = g.color(ColorToken.ACCENT_DIM) & 0x00FFFFFF | 0x90000000;
        for (UiNode table : tables) {
            Panel panel = cellPanel(table);
            if (panel == null) continue;
            CellLayout.Tracks tracks = tracksOf(panel);
            for (int row = 0; row < tracks.rowCount(); row++) {
                for (int column = 0; column < tracks.columnCount(); column++) {
                    Rect cell = cellRect(table, column, row, 1, 1);
                    if (cell != null && !cell.isEmpty()) g.outline(cell, line);
                }
            }
        }
        if (target != null) highlight(g, cellRect(target.table(), target.column(), target.row(), 1, 1), ColorToken.ACCENT);
        TrackLine activeLine = drag != null ? drag.line : trackLineAt(mouseX, mouseY);
        if (activeLine != null) paintTrackLine(g, activeLine);
        if (drag == null || !drag.started || drag.mode != Mode.SPAN || drag.node == null) return;
        UiNode table = cellParentOf(drag.node);
        CellLayout.Cell from = table == null ? null : EditorRules.cells(table).get(drag.node);
        if (table == null || from == null) return;
        int[] span = spanTarget(drag, table, drag.node, from, drag.currentX, drag.currentY);
        highlight(g, cellRect(table, from.column(), from.row(), span[0], span[1]), ColorToken.ACCENT);
    }

    @Nullable
    private UiNode containerAt(UiNode node, double lx, double ly, List<UiNode> moving) {
        if (moving.contains(node)) return null;
        Rect rect = rectOf(node);
        if (rect == null || !rect.contains(lx, ly)) return null;
        List<UiNode> children = node.children();
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode hit = containerAt(children.get(i), lx, ly, moving);
            if (hit != null) return hit;
        }
        return EditorRules.isContainer(node) ? node : null;
    }

    @Nullable
    EditorRules.Drop dropAt(double lx, double ly, List<UiNode> moving, double grabX, double grabY) {
        if (previewing || ui == null || !contentRect().contains(lx, ly)) return null;
        UiNode parent = containerAt(editor.document().root(), lx, ly, moving);
        if (parent == null) return null;
        List<UiNode> rest = EditorRules.remaining(parent, moving);
        String layout = EditorRules.layoutOf(parent);
        if (EditorRules.isCellContainer(parent)) {
            int[] cell = cellAt(parent, lx, ly);
            if (cell != null) return EditorRules.Drop.cell(parent, rest.size(), cell[0], cell[1]);
            return parent.children().containsAll(moving) && !moving.isEmpty() ? null : EditorRules.Drop.into(parent, rest.size());
        }
        if ((layout.equals("absolute") || layout.equals("anchor")) && ui.contentOf(parent) instanceof Panel panel) {
            int x = (int) Math.round(panel.toChildX(panel.fromScreenX(lx - grabX + screenX())));
            int y = (int) Math.round(panel.toChildY(panel.fromScreenY(ly - grabY + screenY())));
            return EditorRules.Drop.at(parent, rest.size(), snap(x), snap(y));
        }
        List<Rect> rects = new ArrayList<>();
        for (UiNode child : rest) rects.add(rectOf(child));
        return EditorRules.Drop.into(parent, EditorRules.insertionIndex(layout, rects, lx, ly));
    }

    private void paintDrop(UiGraphics g) {
        EditorRules.Drop drop = editor.activeDrop();
        Rect parent = drop == null ? null : rectOf(drop.parent());
        if (parent == null) return;
        int accent = g.color(ColorToken.ACCENT);
        g.outline(parent, accent);
        List<UiNode> moving = editor.draggedNodes();
        UiNode root = editor.document().root();
        if (EditorRules.isCellContainer(drop.parent())) {
            CellLayout.Cell cell = EditorRules.dropCell(root, moving, drop);
            ColorToken token = EditorRules.dropBlocked(root, moving, drop) ? ColorToken.NEGATIVE : ColorToken.ACCENT;
            highlight(g, cellRect(drop.parent(), cell.column(), cell.row(), cell.columns(), cell.rows()), token);
            return;
        }
        Rect line = drop.positioned() ? null : insertLine(drop, parent, moving);
        if (line != null) g.fill(line, accent);
    }

    @Nullable
    private Rect insertLine(EditorRules.Drop drop, Rect parent, List<UiNode> moving) {
        String layout = EditorRules.layoutOf(drop.parent());
        boolean across = layout.equals("vertical") || layout.equals("form");
        if (!across && !layout.equals("horizontal") && !layout.equals("flow")) return null;
        List<UiNode> rest = EditorRules.remaining(drop.parent(), moving);
        Rect next = drop.index() < rest.size() ? rectOf(rest.get(drop.index())) : null;
        Rect previous = drop.index() > 0 && drop.index() <= rest.size() ? rectOf(rest.get(drop.index() - 1)) : null;
        if (across) {
            int y = next != null ? next.y() - 1 : previous != null ? previous.bottom() : parent.y() + 1;
            return new Rect(parent.x() + 1, y, Math.max(1, parent.w() - 2), 2);
        }
        Rect beside = next != null ? next : previous;
        int x = next != null ? next.x() - 1 : previous != null ? previous.right() : parent.x() + 1;
        return beside != null ? new Rect(x, beside.y(), 2, beside.h()) : new Rect(x, parent.y() + 1, 2, Math.max(1, parent.h() - 2));
    }

    private static void highlight(UiGraphics g, @Nullable Rect rect, ColorToken token) {
        if (rect == null || rect.isEmpty()) return;
        g.fill(rect, g.color(token) & 0x00FFFFFF | 0x40000000);
        g.outline(rect, g.color(token));
    }

    @Override
    protected void paintBackground(UiGraphics g) {
        super.paintBackground(g);
        if (!grid) return;
        Rect content = contentRect();
        int step = Math.max(2, Math.round(GRID * 2 * scale()));
        int color = g.color(ColorToken.BORDER_SOFT) & 0x00FFFFFF | 0x30000000;
        int startX = content.x() + Math.floorMod(Math.round(panX * scale()), step);
        int startY = content.y() + Math.floorMod(Math.round(panY * scale()), step);
        for (int x = startX; x < content.right(); x += step) g.vLine(x, content.y(), content.bottom(), color);
        for (int y = startY; y < content.bottom(); y += step) g.hLine(content.x(), content.right(), y, color);
    }

    @Override
    protected void paintForeground(UiGraphics g) {
        super.paintForeground(g);
        Rect content = contentRect();
        g.pushScissor(content);
        if (previewing) {
            Component badge = Component.literal("Preview");
            int w = g.textWidth(badge) + 6;
            g.fill(new Rect(content.right() - w - 2, content.y() + 2, w, 11), g.color(ColorToken.ACCENT_DIM));
            g.text(badge, content.right() - w + 1, content.y() + 4, g.color(ColorToken.TEXT), false);
            g.popScissor();
            return;
        }
        paintCells(g);
        paintOverflow(g);
        UiNode selected = editor.selected();
        if (hoverNode != null && !editor.isSelected(hoverNode)) {
            Rect r = rectOf(hoverNode);
            if (r != null) g.outline(r, g.color(ColorToken.FOCUS) & 0x00FFFFFF | 0x90000000);
        }
        if (editor.isGroup()) {
            paintGroup(g, content);
        } else if (selected != null) {
            Rect r = rectOf(selected);
            if (r != null) {
                UiNode parent = editor.document().root().parentOf(selected);
                Rect parentRect = parent == null ? null : rectOf(parent);
                if (parentRect != null) g.outline(parentRect, g.color(ColorToken.ACCENT_DIM));
                int accent = g.color(ColorToken.ACCENT);
                g.outline(r.grow(1), accent);
                for (int[] handle : handles(selected)) {
                    Rect hr = handleRect(r.grow(1), handle[0], handle[1]);
                    g.fill(hr, accent);
                    g.outline(hr, 0xFF000000);
                }
                Component tag = Component.literal(overflows(selected)
                        ? UiEditorScreen.describe(selected) + " (overflows parent)"
                        : UiEditorScreen.describe(selected));
                int tw = g.textWidth(tag) + 4;
                int ty = r.y() - 11 >= content.y() ? r.y() - 11 : r.bottom() + 2;
                g.fill(new Rect(r.x(), ty, tw, 10), accent);
                g.text(tag, r.x() + 2, ty + 1, 0xFF000000, false);
            }
        }
        paintDrop(g);
        paintGuides(g);
        if (drag != null && drag.mode == Mode.MARQUEE && drag.started) {
            Rect marquee = marqueeRect(drag);
            g.fill(marquee, g.color(ColorToken.ACCENT) & 0x00FFFFFF | 0x30000000);
            g.outline(marquee, g.color(ColorToken.ACCENT));
        }
        g.popScissor();
    }

    private boolean overflows(UiNode node) {
        if (ui == null) return false;
        Widget widget = ui.widgetOf(node);
        return widget != null && widget.parent() != this && Overflow.overflowsParent(widget);
    }

    private void paintOverflow(UiGraphics g) {
        if (ui == null) return;
        int color = g.color(ColorToken.NEGATIVE);
        walk(editor.document().root(), new ArrayList<>(), (path, node) -> {
            if (!overflows(node)) return;
            Rect r = rectOf(node);
            if (r == null) return;
            g.outline(r, color);
            g.outline(r.grow(1), color & 0x00FFFFFF | 0x60000000);
        });
    }

    private void paintGroup(UiGraphics g, Rect content) {
        int accent = g.color(ColorToken.ACCENT);
        Rect first = null;
        for (UiNode node : editor.group()) {
            Rect r = rectOf(node);
            if (r == null) continue;
            g.outline(r.grow(1), accent);
            if (first == null) first = r;
        }
        if (first == null) return;
        Component tag = Component.literal(editor.selectionCount() + " widgets");
        int ty = first.y() - 11 >= content.y() ? first.y() - 11 : first.bottom() + 2;
        g.fill(new Rect(first.x(), ty, g.textWidth(tag) + 4, 10), accent);
        g.text(tag, first.x() + 2, ty + 1, 0xFF000000, false);
    }

    private static Rect marqueeRect(Drag drag) {
        return Rect.fromCorners((int) drag.startX, (int) drag.startY, (int) drag.currentX, (int) drag.currentY);
    }

    @Override
    public void updateHover(double lx, double ly) {
        mouseX = lx;
        mouseY = ly;
        if (previewing) {
            super.updateHover(lx, ly);
            return;
        }
        super.clearHover();
        hoverNode = contains(lx, ly) ? nodeAt(lx, ly) : null;
    }

    @Override
    public void clearHover() {
        super.clearHover();
        hoverNode = null;
        mouseX = -1;
        mouseY = -1;
    }

    @Override
    public void collectFocusable(List<Widget> out) {
        if (previewing) {
            super.collectFocusable(out);
        } else if (isInteractive() && isFocusable()) {
            out.add(this);
        }
    }

    @Override
    @Nullable
    protected CursorType ownCursor() {
        if (previewing) return null;
        if (drag != null) {
            return switch (drag.mode) {
                case PAN, MOVE, DROP -> CursorType.HAND;
                case RESIZE, SPAN, TRACK -> resizeCursor(drag.hx, drag.hy);
                case MARQUEE -> CursorType.CROSSHAIR;
            };
        }
        UiNode selected = editor.selected();
        if (selected != null && !editor.isGroup()) {
            int[] handle = handleAt(selected, mouseX, mouseY);
            if (handle != null) return resizeCursor(handle[0], handle[1]);
        }
        TrackLine line = trackLineAt(mouseX, mouseY);
        if (line != null) return line.column() ? CursorType.HRESIZE : CursorType.VRESIZE;
        return null;
    }

    private static CursorType resizeCursor(int hx, int hy) {
        if (hx != 0 && hy != 0) return CursorType.CROSSHAIR;
        return hx != 0 ? CursorType.HRESIZE : CursorType.VRESIZE;
    }

    @Override
    public boolean passesInputToChildren() {
        return previewing;
    }

    @Override
    protected boolean dispatchMouseClicked(double lx, double ly, int button) {
        return previewing && super.dispatchMouseClicked(lx, ly, button);
    }

    @Override
    protected boolean dispatchMouseReleased(double lx, double ly, int button) {
        return previewing && drag == null && super.dispatchMouseReleased(lx, ly, button);
    }

    @Override
    protected boolean dispatchMouseDragged(double lx, double ly, int button, double dx, double dy) {
        return previewing && drag == null && super.dispatchMouseDragged(lx, ly, button, dx, dy);
    }

    @Override
    protected boolean dispatchMouseScrolled(double lx, double ly, double scrollX, double scrollY) {
        return previewing && !Modifiers.ctrl() && super.dispatchMouseScrolled(lx, ly, scrollX, scrollY);
    }

    @Override
    protected boolean dispatchMouseDoubleClicked(double lx, double ly, int button) {
        return previewing && super.dispatchMouseDoubleClicked(lx, ly, button);
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        requestFocus();
        if (button == MouseButtons.MIDDLE) {
            drag = new Drag(Mode.PAN, null, 0, 0, lx, ly, panX, panY, 0, 0, 1);
            return true;
        }
        if (previewing) return true;
        UiDocument doc = editor.document();
        UiNode selected = editor.selected();
        boolean left = button == MouseButtons.LEFT;
        if (left && selected != null && !editor.isGroup() && !Modifiers.ctrl() && !Modifiers.shift()) {
            int[] handle = handleAt(selected, lx, ly);
            Rect r = handle == null ? null : rectOf(selected);
            if (handle != null && r != null && cellParentOf(selected) != null && !Modifiers.alt()) {
                drag = new Drag(Mode.SPAN, selected, handle[0], handle[1], lx, ly, 0, 0, 0, 0, 1);
                drag.currentX = lx;
                drag.currentY = ly;
                return true;
            }
            if (handle != null && r != null) {
                int[] pos = EditorRules.position(doc, selected);
                double s = scaleFor(selected);
                drag = new Drag(Mode.RESIZE, selected, handle[0], handle[1], lx, ly, pos[0], pos[1],
                        (int) Math.round(r.w() / s), (int) Math.round(r.h() / s), s);
                if (EditorRules.resizesFromAnyEdge(doc, selected)) prepareGuides(drag, List.of(selected));
                return true;
            }
        }
        if (left && !Modifiers.ctrl() && !Modifiers.shift()) {
            TrackLine line = trackLineAt(lx, ly);
            if (line != null) {
                startTrackDrag(line, lx, ly);
                return true;
            }
        }
        UiNode node = nodeAt(lx, ly);
        if (button == MouseButtons.RIGHT) {
            if (node != null) editor.selectForMenu(node);
            UiNode table = editor.isGroup() ? null : cellContainerOf(node);
            editor.setTargetCell(editor.isGroup() ? null : emptyCellAt(node, lx, ly));
            editor.openNodeMenu(editor.selected(), this, (int) lx, (int) ly, table, table == null ? null : cellAt(table, lx, ly));
            return true;
        }
        if (left && node != null && Modifiers.ctrl()) {
            editor.toggleSelect(node);
            return true;
        }
        if (left && node != null && Modifiers.shift()) {
            if (EditorRules.isContainer(node)) {
                drag = new Drag(Mode.MARQUEE, node, 0, 0, lx, ly, 0, 0, 0, 0, 1);
                drag.currentX = lx;
                drag.currentY = ly;
            } else {
                editor.addSelect(node);
            }
            return true;
        }
        boolean keepGroup = left && node != null && editor.isGroup() && editor.isSelected(node);
        if (!keepGroup) editor.select(node);
        editor.setTargetCell(left && !keepGroup ? emptyCellAt(node, lx, ly) : null);
        if (node != null && left) {
            if (node == doc.root()) {
                drag = new Drag(Mode.PAN, null, 0, 0, lx, ly, panX, panY, 0, 0, 1);
            } else {
                startNodeDrag(node, keepGroup, lx, ly);
            }
        }
        return true;
    }

    private void startNodeDrag(UiNode node, boolean keepGroup, double lx, double ly) {
        UiDocument doc = editor.document();
        List<UiNode> moving = keepGroup ? editor.group() : List.of(node);
        List<Member> members = moveMembers(moving);
        boolean live = members.size() == moving.size() && EditorRules.sameParent(doc.root(), moving);
        int[] pos = EditorRules.position(doc, node);
        drag = new Drag(live ? Mode.MOVE : Mode.DROP, node, 0, 0, lx, ly, pos[0], pos[1], 0, 0, scaleFor(node));
        drag.members = members;
        drag.moving = moving;
        Rect rect = rectOf(node);
        if (rect != null) {
            drag.grabX = lx - rect.x();
            drag.grabY = ly - rect.y();
        }
        if (keepGroup) drag.collapseTo = node;
        if (live) prepareGuides(drag, moving);
    }

    boolean isDragging() {
        return drag != null;
    }

    boolean cancelDrag() {
        Drag cancelled = drag;
        if (cancelled == null) return false;
        drag = null;
        if (cancelled.mode == Mode.PAN) {
            panX = cancelled.x;
            panY = cancelled.y;
            if (preview != null) preview.setPos(panX, panY);
        } else if (cancelled.before != null) {
            editor.restoreState(cancelled.before, cancelled.wasDirty);
        }
        return true;
    }

    private List<Member> moveMembers(List<UiNode> nodes) {
        UiDocument doc = editor.document();
        List<Member> members = new ArrayList<>();
        for (UiNode node : nodes) {
            if (node == doc.root() || !EditorRules.canMove(doc, node)) continue;
            int[] pos = EditorRules.position(doc, node);
            members.add(new Member(node, pos[0], pos[1]));
        }
        return members;
    }

    @Override
    protected boolean onMouseDragged(double lx, double ly, int button, double dx, double dy) {
        if (drag == null) return previewing;
        if (drag.mode == Mode.PAN) {
            panX = drag.x + (int) Math.round((lx - drag.startX) / scale());
            panY = drag.y + (int) Math.round((ly - drag.startY) / scale());
            if (preview != null) preview.setPos(panX, panY);
            return true;
        }
        if (drag.mode == Mode.MARQUEE || drag.mode == Mode.SPAN) {
            drag.currentX = lx;
            drag.currentY = ly;
            if (Math.abs(lx - drag.startX) >= 2 || Math.abs(ly - drag.startY) >= 2) drag.started = true;
            return true;
        }
        if (!drag.started) {
            if (Math.abs(lx - drag.startX) < 2 && Math.abs(ly - drag.startY) < 2) return true;
            drag.started = true;
            if (drag.mode == Mode.RESIZE || drag.mode == Mode.TRACK) {
                drag.before = editor.state();
                drag.wasDirty = editor.isDirty();
            } else {
                editor.beginDrag(drag.moving, drag.grabX, drag.grabY, drag.mode == Mode.MOVE);
            }
        }
        if (drag.mode == Mode.DROP) {
            editor.dragMoved(lx + screenX(), ly + screenY());
            return true;
        }
        if (drag.mode == Mode.TRACK && drag.line != null) {
            boolean column = drag.line.column();
            int delta = (int) Math.round((column ? lx - drag.startX : ly - drag.startY) / drag.scale);
            EditorRules.resizeTrackLine(drag.line.table(), column, drag.line.index(), drag.trackSizes, drag.measured, delta, Modifiers.shift() ? 1 : GRID);
            editor.documentChanged(false);
            return true;
        }
        UiDocument doc = editor.document();
        UiNode node = drag.node;
        if (node == null) return true;
        int ddx = (int) Math.round((lx - drag.startX) / drag.scale);
        int ddy = (int) Math.round((ly - drag.startY) / drag.scale);
        if (drag.mode == Mode.MOVE) {
            int moveX = movedBy(drag, true, drag.box.x(), drag.box.w(), drag.x, ddx);
            int moveY = movedBy(drag, false, drag.box.y(), drag.box.h(), drag.y, ddy);
            for (Member member : drag.members) {
                EditorRules.setPosition(doc, member.node(), member.x() + moveX, member.y() + moveY);
            }
        } else {
            int x = drag.x;
            int y = drag.y;
            int w = drag.w;
            int h = drag.h;
            if (drag.hx > 0) w = Math.max(HANDLE, resizedTo(drag, true, drag.box.right(), drag.w, ddx));
            if (drag.hy > 0) h = Math.max(HANDLE, resizedTo(drag, false, drag.box.bottom(), drag.h, ddy));
            if (drag.hx < 0) {
                int right = drag.x + drag.w;
                x = Math.min(right - HANDLE, resizedTo(drag, true, drag.box.x(), drag.x, ddx));
                w = right - x;
            }
            if (drag.hy < 0) {
                int bottom = drag.y + drag.h;
                y = Math.min(bottom - HANDLE, resizedTo(drag, false, drag.box.y(), drag.y, ddy));
                h = bottom - y;
            }
            if (drag.hx < 0 || drag.hy < 0) EditorRules.setPosition(doc, node, x, y);
            EditorRules.setSize(doc, node, w, h, drag.hx != 0, drag.hy != 0);
        }
        editor.documentChanged(false);
        if (drag.mode == Mode.MOVE) editor.dragMoved(lx + screenX(), ly + screenY());
        return true;
    }

    @Override
    protected boolean onMouseReleased(double lx, double ly, int button) {
        Drag finished = drag;
        drag = null;
        if (finished != null && finished.mode == Mode.MARQUEE) {
            finishMarquee(finished);
            return true;
        }
        if (finished != null && finished.mode == Mode.SPAN) {
            if (finished.started) finishSpan(finished, lx, ly);
            return true;
        }
        if (finished != null && finished.started && (finished.mode == Mode.RESIZE || finished.mode == Mode.TRACK)) {
            if (finished.before != null) editor.commitEdit(finished.before);
            editor.refreshProperties();
        } else if (finished != null && finished.started) {
            editor.finishDrag(lx + screenX(), ly + screenY());
        } else if (finished != null && finished.collapseTo != null) {
            editor.select(finished.collapseTo);
        }
        return finished != null || !previewing;
    }

    private void finishSpan(Drag finished, double lx, double ly) {
        UiNode table = finished.node == null ? null : cellParentOf(finished.node);
        CellLayout.Cell from = table == null ? null : EditorRules.cells(table).get(finished.node);
        if (table == null || from == null) return;
        int[] span = spanTarget(finished, table, finished.node, from, lx, ly);
        if (span[0] != from.columns() || span[1] != from.rows()) editor.setSpan(table, finished.node, span[0], span[1]);
    }

    private void finishMarquee(Drag finished) {
        UiNode container = finished.node;
        if (container == null) return;
        if (!finished.started) {
            editor.addSelect(container);
            return;
        }
        Rect marquee = marqueeRect(finished);
        List<UiNode> hits = new ArrayList<>();
        for (UiNode child : container.children()) {
            Rect r = rectOf(child);
            if (r != null && r.intersects(marquee)) hits.add(child);
        }
        editor.selectGroup(hits, null);
    }

    @Override
    protected boolean onMouseScrolled(double lx, double ly, double scrollX, double scrollY) {
        if (Modifiers.ctrl()) {
            setZoom(scale() + (scrollY > 0 ? 0.25f : -0.25f));
            return true;
        }
        int step = (int) Math.round(12 / scale());
        if (Modifiers.shift()) {
            panX += (int) Math.signum(scrollY) * step;
        } else {
            panY += (int) Math.signum(scrollY) * step;
            panX += (int) Math.signum(scrollX) * step;
        }
        if (preview != null) preview.setPos(panX, panY);
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int scanCode, int modifiers) {
        if (previewing) return false;
        UiNode selected = editor.selected();
        if (selected == null) return false;
        int dx = 0;
        int dy = 0;
        switch (key) {
            case InputConstants.KEY_LEFT -> dx = -1;
            case InputConstants.KEY_RIGHT -> dx = 1;
            case InputConstants.KEY_UP -> dy = -1;
            case InputConstants.KEY_DOWN -> dy = 1;
            default -> {
                return false;
            }
        }
        if (Modifiers.alt()) return false;
        UiDocument doc = editor.document();
        List<Member> members = moveMembers(editor.isGroup() ? editor.group() : List.of(selected));
        if (members.isEmpty()) return false;
        int step = Modifiers.shift() ? GRID : 1;
        editor.recordUndo("nudge");
        for (Member member : members) {
            EditorRules.setPosition(doc, member.node(), member.x() + dx * step, member.y() + dy * step);
        }
        editor.documentChanged(false);
        editor.refreshProperties();
        return true;
    }

    private static int snap(int value) {
        if (Modifiers.shift()) return value;
        return Math.round(value / (float) GRID) * GRID;
    }
}
