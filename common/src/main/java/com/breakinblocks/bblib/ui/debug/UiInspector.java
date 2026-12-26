package com.breakinblocks.bblib.ui.debug;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.ui.color.Theme;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.style.SurfaceState;
import com.breakinblocks.bblib.ui.style.SurfaceStyle;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.TabPanel;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Anchor;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Insets;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class UiInspector {
    public static final int DUMP_KEY = GLFW.GLFW_KEY_F8;
    private static final int PANEL_COLOR = 0xC0FF55FF;
    private static final int WIDGET_COLOR = 0x9055FFFF;
    private static final int HOVER_FILL = 0x30FFFF55;
    private static final int HOVER_OUTLINE = 0xFFFFFF55;
    private static final int CONTENT_COLOR = 0xC055FF55;

    private static boolean enabled;

    private UiInspector() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean toggle() {
        enabled = !enabled;
        return enabled;
    }

    public static void render(UiRoot root, UiGraphics g) {
        g.pushZ(Painter.Z_OVERLAY + 1000);
        for (Widget child : root.children()) {
            outline(g, child);
        }
        for (UiRoot.Layer layer : root.layers()) {
            outline(g, layer.widget());
        }
        Widget hovered = hovered(root, g.mouseX(), g.mouseY());
        if (hovered != null) {
            Rect r = hovered.screenRect();
            g.fill(r, HOVER_FILL);
            g.outline(r, HOVER_OUTLINE);
            if (hovered instanceof Panel panel) {
                g.outline(panel.toScreenRect(panel.contentRect()), CONTENT_COLOR);
            }
            g.clearTooltip();
            g.tooltip(describe(hovered));
        }
        g.popZ();
    }

    private static void outline(UiGraphics g, Widget widget) {
        if (!widget.isVisible()) return;
        g.outline(widget.screenRect(), widget instanceof Panel ? PANEL_COLOR : WIDGET_COLOR);
        if (widget instanceof Panel panel) {
            for (Widget child : panel.children()) {
                outline(g, child);
            }
        }
    }

    public static boolean handleKey(UiRoot root, int key) {
        if (!enabled || key != DUMP_KEY) return false;
        Minecraft mc = Minecraft.getInstance();
        double scale = mc.getWindow().getGuiScale();
        double mx = mc.mouseHandler.xpos() / scale;
        double my = mc.mouseHandler.ypos() / scale;
        Widget target = hovered(root, mx, my);
        String dump = dump(target == null ? root : target);
        mc.keyboardHandler.setClipboard(dump);
        BBLib.LOGGER.info("BBLib UI dump:\n{}", dump);
        return true;
    }

    @Nullable
    public static Widget hovered(UiRoot root, double screenX, double screenY) {
        List<UiRoot.Layer> layers = root.layers();
        for (int i = layers.size() - 1; i >= 0; i--) {
            UiRoot.Layer layer = layers.get(i);
            Widget hit = deepest(layer.widget(), screenX, screenY);
            if (hit != null) return hit;
            if (layer.modal()) return null;
        }
        List<Widget> children = root.children();
        for (int i = children.size() - 1; i >= 0; i--) {
            Widget hit = deepest(children.get(i), screenX, screenY);
            if (hit != null) return hit;
        }
        return null;
    }

    @Nullable
    private static Widget deepest(Widget widget, double screenX, double screenY) {
        if (!widget.isVisible() || !widget.screenRect().contains(screenX, screenY)) return null;
        if (widget instanceof Panel panel) {
            List<Widget> children = panel.children();
            for (int i = children.size() - 1; i >= 0; i--) {
                Widget hit = deepest(children.get(i), screenX, screenY);
                if (hit != null) return hit;
            }
        }
        return widget;
    }

    public static String name(Widget widget) {
        Class<?> type = widget.getClass();
        String name = type.getSimpleName();
        while (name.isEmpty() && type.getSuperclass() != null) {
            type = type.getSuperclass();
            name = type.getSimpleName();
        }
        return widget.id() == null ? name : name + "#" + widget.id();
    }

    public static List<Component> describe(Widget widget) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(name(widget)).withStyle(ChatFormatting.YELLOW));
        Rect b = widget.bounds();
        lines.add(Component.literal("bounds " + b.x() + "," + b.y() + " " + b.w() + "x" + b.h()
                + "  screen " + widget.screenX() + "," + widget.screenY()));
        Size preferred = widget.preferredSize();
        lines.add(Component.literal("preferred " + preferred.w() + "x" + preferred.h()));
        String layout = layoutData(widget.layoutData());
        if (!layout.isEmpty()) lines.add(Component.literal("layout data " + layout));
        if (widget instanceof Panel panel) {
            lines.add(Component.literal("layout " + simpleName(panel.layoutStrategy()) + "  padding " + insets(panel.padding())
                    + "  chrome " + panel.chrome().name().toLowerCase(Locale.ROOT)));
            lines.add(Component.literal(panel.children().size() + " children"));
        }
        String style = style(widget);
        if (!style.isEmpty()) lines.add(Component.literal(style).withStyle(ChatFormatting.AQUA));
        Panel parent = widget.parent();
        if (parent != null) {
            lines.add(Component.literal("in " + name(parent) + " (" + simpleName(parent.layoutStrategy()) + ")").withStyle(ChatFormatting.GRAY));
        }
        String flags = flags(widget);
        if (!flags.isEmpty()) lines.add(Component.literal(flags).withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("F8 copies this subtree").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    private static String style(Widget widget) {
        List<String> parts = new ArrayList<>();
        String kind = null;
        if (widget instanceof Button button) {
            kind = button.surfaceKind();
            if (button.variant() != Button.Variant.DEFAULT) parts.add("variant " + button.variant().id());
            if (button.controlSize() != null) parts.add("size " + button.controlSize().id());
        } else if (widget instanceof Panel panel && panel.chromeSurface() != null) {
            kind = panel.chromeSurface();
        }
        if (widget instanceof TabPanel tabs) parts.add("tabs " + tabs.tabStyle().name().toLowerCase(Locale.ROOT));
        Theme theme = widget.root() != null ? widget.root().theme() : Themes.getDefault();
        for (Widget w = widget; w != null; w = w.parent()) {
            if (w.themeOverride() != null) {
                parts.add(w == widget ? "scoped theme" : "scoped theme from " + name(w));
                break;
            }
        }
        if (kind != null) {
            SurfaceStyle.Resolved resolved = theme.resolved(kind, SurfaceState.NONE);
            parts.add(0, "surface " + kind + "  " + resolved.mode().id() + " r" + resolved.radius());
        }
        if (parts.isEmpty()) return "";
        return String.join("  ", parts) + "  (" + theme.id() + ", " + theme.style().name().toLowerCase(Locale.ROOT) + ")";
    }

    public static String dump(Widget widget) {
        StringBuilder out = new StringBuilder();
        dump(widget, 0, out);
        return out.toString();
    }

    private static void dump(Widget widget, int depth, StringBuilder out) {
        Rect b = widget.bounds();
        out.append("  ".repeat(depth)).append(name(widget))
                .append(" [").append(b.x()).append(',').append(b.y()).append(' ').append(b.w()).append('x').append(b.h()).append(']');
        String layout = layoutData(widget.layoutData());
        if (!layout.isEmpty()) out.append(" {").append(layout).append('}');
        if (widget instanceof Panel panel) out.append(" layout=").append(simpleName(panel.layoutStrategy()));
        String flags = flags(widget);
        if (!flags.isEmpty()) out.append(" (").append(flags).append(')');
        out.append('\n');
        if (widget instanceof Panel panel) {
            for (Widget child : panel.children()) {
                dump(child, depth + 1, out);
            }
        }
    }

    public static String layoutData(LayoutData data) {
        List<String> parts = new ArrayList<>();
        if (data.anchor() != Anchor.TOP_LEFT) parts.add("anchor=" + data.anchor().name().toLowerCase(Locale.ROOT));
        if (data.offsetX() != 0 || data.offsetY() != 0) parts.add("offset=" + data.offsetX() + "," + data.offsetY());
        if (data.hasRelativePos()) parts.add("relPos=" + data.relativeX() + "," + data.relativeY());
        if (data.hasRelativeW() || data.hasRelativeH()) parts.add("relSize=" + data.relativeW() + "," + data.relativeH());
        if (data.fixedW() >= 0 || data.fixedH() >= 0) parts.add("size=" + dim(data.fixedW()) + "x" + dim(data.fixedH()));
        if (data.weight() > 0) parts.add("weight=" + data.weight());
        if (data.fill()) parts.add("fill");
        if (data.crossAlign() != Align.START) parts.add("cross=" + data.crossAlign().name().toLowerCase(Locale.ROOT));
        if (!data.margin().equals(Insets.NONE)) parts.add("margin=" + insets(data.margin()));
        if (data.column() >= 0 || data.row() >= 0) parts.add("cell=" + data.column() + "," + data.row());
        if (data.columnSpan() > 1 || data.rowSpan() > 1) parts.add("span=" + data.columnSpan() + "x" + data.rowSpan());
        if (data.lineBreak()) parts.add("lineBreak");
        return String.join(" ", parts);
    }

    private static String flags(Widget widget) {
        List<String> parts = new ArrayList<>();
        if (!widget.isVisible()) parts.add("hidden");
        if (!widget.isEnabled()) parts.add("disabled");
        if (widget.isFocused()) parts.add("focused");
        return String.join(" ", parts);
    }

    private static String dim(int value) {
        return value >= 0 ? Integer.toString(value) : "auto";
    }

    private static String insets(Insets insets) {
        return insets.left() + "," + insets.top() + "," + insets.right() + "," + insets.bottom();
    }

    private static String simpleName(Object value) {
        String name = value.getClass().getSimpleName();
        return name.isEmpty() ? value.getClass().getName() : name;
    }
}
