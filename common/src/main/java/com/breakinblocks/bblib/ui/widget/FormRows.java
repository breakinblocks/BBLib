package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.Layout;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FormRows extends Panel {
    public static final int LABEL_HEIGHT = 9;
    public static final int SECTION_HEIGHT = 12;

    public enum Kind {
        ROW,
        SECTION,
        FULL,
        BUTTONS
    }

    public record Entry(Kind kind, @Nullable Label label, Widget widget, int height) {
    }

    private final List<Entry> entries = new ArrayList<>();
    private int gap = 4;
    private int labelGap = 6;
    private int sectionGap = 4;
    private int rowHeight = 14;
    private int labelWidth = -1;

    public FormRows() {
        layout(new RowsLayout());
    }

    public FormRows gap(int gap) {
        this.gap = Math.max(0, gap);
        requestLayout();
        return this;
    }

    public FormRows labelGap(int gap) {
        this.labelGap = Math.max(0, gap);
        requestLayout();
        return this;
    }

    public FormRows sectionGap(int gap) {
        this.sectionGap = Math.max(0, gap);
        requestLayout();
        return this;
    }

    public FormRows rowHeight(int height) {
        this.rowHeight = Math.max(1, height);
        requestLayout();
        return this;
    }

    public FormRows labelWidth(int width) {
        this.labelWidth = width;
        requestLayout();
        return this;
    }

    public FormRows row(String label, Widget control) {
        return row(Component.literal(label), control, 0);
    }

    public FormRows row(Component label, Widget control) {
        return row(label, control, 0);
    }

    public FormRows row(Component label, Widget control, int height) {
        Label text = new Label(label).dim();
        text.visibleWhen(control::isVisible);
        add(text);
        add(control);
        entries.add(new Entry(Kind.ROW, text, control, height));
        requestLayout();
        return this;
    }

    public FormRows section(String title) {
        return section(Component.literal(title));
    }

    public FormRows section(Component title) {
        Label header = new Label(title).header(true);
        add(header);
        entries.add(new Entry(Kind.SECTION, null, header, SECTION_HEIGHT));
        requestLayout();
        return this;
    }

    public FormRows full(Widget widget) {
        return full(widget, 0);
    }

    public FormRows full(Widget widget, int height) {
        add(widget);
        entries.add(new Entry(Kind.FULL, null, widget, height));
        requestLayout();
        return this;
    }

    public FormRows buttons(Widget... buttons) {
        Panel bar = new Panel().layout(LinearLayout.horizontal(4).mainAlign(Align.END).crossAlign(Align.CENTER));
        for (Widget button : buttons) {
            bar.add(button, LayoutData.create().height(rowHeight));
        }
        add(bar);
        entries.add(new Entry(Kind.BUTTONS, null, bar, rowHeight));
        requestLayout();
        return this;
    }

    @Override
    public void remove(Widget child) {
        Entry match = null;
        for (Entry entry : entries) {
            if (entry.widget() == child) {
                match = entry;
                break;
            }
        }
        super.remove(child);
        if (match != null) {
            entries.remove(match);
            if (match.label() != null) super.remove(match.label());
        }
    }

    @Override
    public void clear() {
        super.clear();
        entries.clear();
    }

    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    @Nullable
    public Label labelOf(Widget control) {
        for (Entry entry : entries) {
            if (entry.widget() == control) return entry.label();
        }
        return null;
    }

    public int resolvedLabelWidth() {
        if (labelWidth >= 0) return labelWidth;
        int widest = 0;
        for (Entry entry : entries) {
            if (entry.kind() == Kind.ROW && entry.label() != null && entry.widget().isVisible()) {
                widest = Math.max(widest, entry.label().preferredSize().w());
            }
        }
        return widest;
    }

    private int heightOf(Entry entry) {
        if (entry.height() > 0) return entry.height();
        LayoutData data = entry.widget().layoutData();
        if (data.fixedH() >= 0) return data.fixedH();
        int preferred = entry.widget().preferredSize().h();
        return entry.kind() == Kind.FULL && preferred > 0 ? preferred : Math.max(rowHeight, preferred);
    }

    private final class RowsLayout implements Layout {
        @Override
        public void apply(Panel panel, Rect content) {
            int labelW = resolvedLabelWidth();
            int controlX = content.x() + labelW + (labelW > 0 ? labelGap : 0);
            int y = content.y();
            boolean first = true;
            for (Entry entry : entries) {
                Widget widget = entry.widget();
                if (!widget.isVisible()) continue;
                if (!first) y += gap + (entry.kind() == Kind.SECTION ? sectionGap : 0);
                first = false;
                int h = heightOf(entry);
                if (entry.kind() == Kind.ROW) {
                    int available = Math.max(0, content.right() - controlX);
                    int fixedW = widget.layoutData().fixedW();
                    int w = fixedW >= 0 ? Math.min(fixedW, available) : available;
                    if (entry.label() != null) {
                        entry.label().setBounds(new Rect(content.x(), y + (h - LABEL_HEIGHT) / 2, labelW, LABEL_HEIGHT));
                    }
                    widget.setBounds(new Rect(controlX, y, w, h));
                } else {
                    widget.setBounds(new Rect(content.x(), y, content.w(), h));
                }
                y += h;
            }
        }

        @Override
        public Size measure(Panel panel) {
            int labelW = resolvedLabelWidth();
            int width = 0;
            int height = 0;
            boolean first = true;
            for (Entry entry : entries) {
                Widget widget = entry.widget();
                if (!widget.isVisible()) continue;
                if (!first) height += gap + (entry.kind() == Kind.SECTION ? sectionGap : 0);
                first = false;
                height += heightOf(entry);
                int w = widget.preferredSize().w();
                if (entry.kind() == Kind.ROW) w += labelW + (labelW > 0 ? labelGap : 0);
                width = Math.max(width, w);
            }
            return new Size(width, height);
        }
    }
}
