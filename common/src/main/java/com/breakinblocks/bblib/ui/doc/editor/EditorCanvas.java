package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.doc.BuiltUi;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiLayouts;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.Modifiers;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.ScrollPanel;
import com.breakinblocks.bblib.ui.widget.TabPanel;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

public class EditorCanvas extends Panel {
    private static final int HANDLE = 4;
    private static final int GRID = 4;
    private static final float MIN_ZOOM = 0.5f;
    private static final float MAX_ZOOM = 4f;

    private enum Mode {
        MOVE, RESIZE, PAN, MARQUEE
    }

    private record Member(UiNode node, int x, int y) {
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
        @Nullable
        UiNode collapseTo;
        double currentX;
        double currentY;
        boolean started;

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
                if (widget instanceof ScrollPanel scroll) scrolls.put(List.copyOf(path), scroll.offset());
            });
        }
        clear();
        UiDocument doc = editor.document();
        try {
            ui = UiLayouts.build(doc);
            preview = ui.root();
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
                if (offset != null && widget instanceof ScrollPanel scroll) scroll.setOffset(offset);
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
                Component tag = Component.literal(UiEditorScreen.describe(selected));
                int tw = g.textWidth(tag) + 4;
                int ty = r.y() - 11 >= content.y() ? r.y() - 11 : r.bottom() + 2;
                g.fill(new Rect(r.x(), ty, tw, 10), accent);
                g.text(tag, r.x() + 2, ty + 1, 0xFF000000, false);
            }
        }
        if (drag != null && drag.mode == Mode.MARQUEE && drag.started) {
            Rect marquee = marqueeRect(drag);
            g.fill(marquee, g.color(ColorToken.ACCENT) & 0x00FFFFFF | 0x30000000);
            g.outline(marquee, g.color(ColorToken.ACCENT));
        }
        g.popScissor();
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
                case PAN, MOVE -> CursorType.HAND;
                case RESIZE -> resizeCursor(drag.hx, drag.hy);
                case MARQUEE -> CursorType.CROSSHAIR;
            };
        }
        UiNode selected = editor.selected();
        if (selected != null && !editor.isGroup()) {
            int[] handle = handleAt(selected, mouseX, mouseY);
            if (handle != null) return resizeCursor(handle[0], handle[1]);
        }
        return null;
    }

    private static CursorType resizeCursor(int hx, int hy) {
        if (hx != 0 && hy != 0) return CursorType.CROSSHAIR;
        return hx != 0 ? CursorType.HRESIZE : CursorType.VRESIZE;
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
        if (button == InputConstants.MOUSE_BUTTON_MIDDLE) {
            drag = new Drag(Mode.PAN, null, 0, 0, lx, ly, panX, panY, 0, 0, 1);
            return true;
        }
        if (previewing) return true;
        UiDocument doc = editor.document();
        UiNode selected = editor.selected();
        boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
        if (left && selected != null && !editor.isGroup() && !Modifiers.ctrl() && !Modifiers.shift()) {
            int[] handle = handleAt(selected, lx, ly);
            Rect r = handle == null ? null : rectOf(selected);
            if (handle != null && r != null) {
                int[] pos = EditorRules.position(doc, selected);
                double s = scaleFor(selected);
                drag = new Drag(Mode.RESIZE, selected, handle[0], handle[1], lx, ly, pos[0], pos[1],
                        (int) Math.round(r.w() / s), (int) Math.round(r.h() / s), s);
                return true;
            }
        }
        UiNode node = nodeAt(lx, ly);
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            if (node != null) editor.selectForMenu(node);
            editor.openNodeMenu(editor.selected(), this, (int) lx, (int) ly);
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
        if (node != null && left) {
            if (node == doc.root()) {
                drag = new Drag(Mode.PAN, null, 0, 0, lx, ly, panX, panY, 0, 0, 1);
            } else {
                List<Member> members = moveMembers(keepGroup ? editor.group() : List.of(node));
                if (keepGroup || !members.isEmpty()) {
                    int[] pos = EditorRules.position(doc, node);
                    drag = new Drag(Mode.MOVE, node, 0, 0, lx, ly, pos[0], pos[1], 0, 0, scaleFor(node));
                    drag.members = members;
                    if (keepGroup) drag.collapseTo = node;
                }
            }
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
        if (drag.mode == Mode.MARQUEE) {
            drag.currentX = lx;
            drag.currentY = ly;
            if (Math.abs(lx - drag.startX) >= 2 || Math.abs(ly - drag.startY) >= 2) drag.started = true;
            return true;
        }
        if (!drag.started) {
            if (Math.abs(lx - drag.startX) < 2 && Math.abs(ly - drag.startY) < 2) return true;
            if (drag.mode == Mode.MOVE && drag.members.isEmpty()) return true;
            drag.started = true;
            editor.recordUndo(null);
        }
        UiDocument doc = editor.document();
        UiNode node = drag.node;
        if (node == null) return true;
        int ddx = (int) Math.round((lx - drag.startX) / drag.scale);
        int ddy = (int) Math.round((ly - drag.startY) / drag.scale);
        if (drag.mode == Mode.MOVE) {
            int moveX = snap(drag.x + ddx) - drag.x;
            int moveY = snap(drag.y + ddy) - drag.y;
            for (Member member : drag.members) {
                EditorRules.setPosition(doc, member.node(), member.x() + moveX, member.y() + moveY);
            }
        } else {
            int x = drag.x;
            int y = drag.y;
            int w = drag.w;
            int h = drag.h;
            if (drag.hx > 0) w = Math.max(HANDLE, snap(drag.w + ddx));
            if (drag.hy > 0) h = Math.max(HANDLE, snap(drag.h + ddy));
            if (drag.hx < 0) {
                int right = drag.x + drag.w;
                x = Math.min(right - HANDLE, snap(drag.x + ddx));
                w = right - x;
            }
            if (drag.hy < 0) {
                int bottom = drag.y + drag.h;
                y = Math.min(bottom - HANDLE, snap(drag.y + ddy));
                h = bottom - y;
            }
            if (drag.hx < 0 || drag.hy < 0) EditorRules.setPosition(doc, node, x, y);
            EditorRules.setSize(doc, node, w, h, drag.hx != 0, drag.hy != 0);
        }
        editor.documentChanged(false);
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
        if (finished != null && finished.started) {
            editor.historyBreak();
            editor.refreshProperties();
        } else if (finished != null && finished.collapseTo != null) {
            editor.select(finished.collapseTo);
        }
        return finished != null || !previewing;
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
