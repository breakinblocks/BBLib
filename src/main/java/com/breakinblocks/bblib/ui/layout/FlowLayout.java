package com.breakinblocks.bblib.ui.layout;

import com.breakinblocks.bblib.ui.core.Layout;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;

import java.util.ArrayList;
import java.util.List;

public final class FlowLayout implements Layout {
    private int gapX;
    private int gapY;
    private Align lineAlign = Align.START;

    private FlowLayout(int gapX, int gapY) {
        this.gapX = gapX;
        this.gapY = gapY;
    }

    public static FlowLayout create() {
        return new FlowLayout(2, 2);
    }

    public static FlowLayout create(int gapX, int gapY) {
        return new FlowLayout(gapX, gapY);
    }

    public FlowLayout gap(int gapX, int gapY) {
        this.gapX = gapX;
        this.gapY = gapY;
        return this;
    }

    public FlowLayout lineAlign(Align align) {
        this.lineAlign = align;
        return this;
    }

    @Override
    public void apply(Panel panel, Rect content) {
        arrange(panel, content, true);
    }

    private Size arrange(Panel panel, Rect content, boolean place) {
        List<Widget> line = new ArrayList<>();
        int lineWidth = 0;
        int lineHeight = 0;
        int maxWidth = 0;
        int y = content.y();
        for (Widget child : panel.children()) {
            if (!child.isVisible()) continue;
            LayoutData data = child.layoutData();
            Size size = Layout.childSize(child);
            int w = size.w() + data.margin().horizontal();
            int h = size.h() + data.margin().vertical();
            boolean overflow = !line.isEmpty() && (lineWidth + gapX + w > content.w() || child.layoutData().lineBreak());
            if (overflow) {
                if (place) placeLine(line, content, y, lineWidth, lineHeight);
                maxWidth = Math.max(maxWidth, lineWidth);
                y += lineHeight + gapY;
                line.clear();
                lineWidth = 0;
                lineHeight = 0;
            }
            if (!line.isEmpty()) lineWidth += gapX;
            lineWidth += w;
            lineHeight = Math.max(lineHeight, h);
            line.add(child);
        }
        if (!line.isEmpty()) {
            if (place) placeLine(line, content, y, lineWidth, lineHeight);
        }
        return new Size(Math.max(maxWidth, lineWidth), y - content.y() + lineHeight);
    }

    private void placeLine(List<Widget> line, Rect content, int y, int lineWidth, int lineHeight) {
        int x = content.x() + lineAlign.offset(content.w(), lineWidth);
        for (Widget child : line) {
            LayoutData data = child.layoutData();
            Size size = Layout.childSize(child);
            int h = data.fill() ? lineHeight - data.margin().vertical() : size.h();
            int offsetY = data.crossAlign().offset(lineHeight - data.margin().vertical(), h);
            child.setBounds(new Rect(x + data.margin().left(), y + data.margin().top() + offsetY, size.w(), h));
            x += size.w() + data.margin().horizontal() + gapX;
        }
    }

    @Override
    public Size measure(Panel panel) {
        int width = panel.width() > 0 ? panel.contentSize().w() : Integer.MAX_VALUE;
        return arrange(panel, new Rect(0, 0, width, 0), false);
    }
}
