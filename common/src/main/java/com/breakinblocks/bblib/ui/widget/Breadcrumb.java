package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.util.UiSounds;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class Breadcrumb extends Widget {
    private record Segment(Component text, @Nullable Runnable action) {
    }

    private final List<Segment> segments = new ArrayList<>();
    private String separator = "/";
    private int gap = 4;
    private double mouseX = -1;
    private double mouseY = -1;

    public Breadcrumb() {
    }

    public Breadcrumb add(Component text, @Nullable Runnable action) {
        segments.add(new Segment(text, action));
        return this;
    }

    public Breadcrumb add(Component text) {
        return add(text, null);
    }

    public Breadcrumb clearSegments() {
        segments.clear();
        return this;
    }

    public Breadcrumb separator(String separator) {
        this.separator = separator == null || separator.isEmpty() ? "/" : separator;
        return this;
    }

    public Breadcrumb gap(int gap) {
        this.gap = Math.max(0, gap);
        return this;
    }

    public int segmentCount() {
        return segments.size();
    }

    @Override
    protected Size measure() {
        var font = TextUtil.font();
        int w = 0;
        int sepW = font.width(separator);
        for (int i = 0; i < segments.size(); i++) {
            w += font.width(segments.get(i).text());
            if (i < segments.size() - 1) w += gap * 2 + sepW;
        }
        return new Size(width() > 0 ? width() : w, height() > 0 ? height() : font.lineHeight);
    }

    private int segmentAt(double lx, double ly) {
        if (ly < 0 || ly >= height()) return -1;
        var font = TextUtil.font();
        int sepW = font.width(separator);
        int x = 0;
        for (int i = 0; i < segments.size(); i++) {
            int w = font.width(segments.get(i).text());
            if (lx >= x && lx < x + w) return i;
            x += w + gap * 2 + sepW;
        }
        return -1;
    }

    private boolean isLink(int index) {
        return index >= 0 && index < segments.size() - 1 && segments.get(index).action() != null;
    }

    @Override
    protected void onMouseMoved(double lx, double ly) {
        mouseX = lx;
        mouseY = ly;
    }

    @Override
    @Nullable
    public CursorType cursor() {
        return isHovered() && isLink(segmentAt(mouseX, mouseY)) ? CursorType.HAND : null;
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (button != 0) return false;
        int index = segmentAt(lx, ly);
        if (!isLink(index)) return false;
        UiSounds.click();
        segments.get(index).action().run();
        return true;
    }

    @Override
    protected void paint(UiGraphics g) {
        int hovered = isHovered() ? segmentAt(mouseX, mouseY) : -1;
        int y = TextUtil.centerY(height());
        int sepW = g.textWidth(separator);
        int dim = g.color(ColorToken.TEXT_DIM);
        int x = 0;
        for (int i = 0; i < segments.size(); i++) {
            Segment segment = segments.get(i);
            Component text = segment.text();
            int w = g.textWidth(text);
            boolean last = i == segments.size() - 1;
            if (last) {
                g.text(text, x, y, isEnabled() ? g.color(ColorToken.TEXT) : g.color(ColorToken.TEXT_DISABLED));
            } else {
                int color = isEnabled() ? g.color(segment.action() != null ? ColorToken.LINK : ColorToken.TEXT_DIM) : g.color(ColorToken.TEXT_DISABLED);
                g.text(text, x, y, color);
                if (hovered == i && isLink(i)) {
                    g.fill(x, y + 9, x + w, y + 10, color);
                }
                g.text(separator, x + w + gap, y, dim, false);
            }
            x += w + gap * 2 + sepW;
        }
    }
}
