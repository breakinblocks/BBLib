package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.anim.Motion;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.color.Colors;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import net.minecraft.util.Util;

public class Skeleton extends Widget {
    private int lines = 1;
    private int barHeight = 8;
    private int gap = 4;

    public Skeleton() {
    }

    public Skeleton(int lines) {
        lines(lines);
    }

    public Skeleton lines(int lines) {
        this.lines = Math.max(1, lines);
        return this;
    }

    public Skeleton barHeight(int height) {
        this.barHeight = Math.max(2, height);
        return this;
    }

    public Skeleton gap(int gap) {
        this.gap = Math.max(0, gap);
        return this;
    }

    @Override
    protected Size measure() {
        int h = lines * barHeight + (lines - 1) * gap;
        return new Size(width() > 0 ? width() : 80, height() > 0 ? height() : h);
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect area = localRect();
        int count = lines;
        int bar = barHeight;
        int spacing = gap;
        if (count == 1) {
            bar = area.h();
        }
        for (int i = 0; i < count; i++) {
            int y = area.y() + i * (bar + spacing);
            if (y + bar > area.bottom() && count > 1) break;
            int w = count > 1 && i == count - 1 ? Math.max(1, area.w() * 6 / 10) : area.w();
            drawBar(g, new Rect(area.x(), y, w, bar));
        }
    }

    private void drawBar(UiGraphics g, Rect bar) {
        Painter.surface(g, bar, SurfaceKind.SKELETON);
        if (Motion.reduced() || bar.w() < 4) return;
        int band = Math.max(8, bar.w() / 3);
        long period = 1600;
        float t = (Util.getMillis() % period) / (float) period;
        int travel = bar.w() + band * 2;
        int start = bar.x() - band + Math.round(travel * t);
        int base = g.color(ColorToken.HIGHLIGHT);
        g.pushScissor(bar);
        for (int dx = 0; dx < band; dx += 2) {
            float tri = 1f - Math.abs((dx + 1f) / band * 2f - 1f);
            int x = start + dx;
            g.fill(x, bar.y(), x + 2, bar.bottom(), Colors.multiplyAlpha(base, 0.4f * tri));
        }
        g.popScissor();
    }
}
