package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.TextUtil;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class Separator extends Widget {
    private static final int LABEL_GAP = 4;

    private final Axis axis;
    @Nullable
    private Component label;

    public Separator(Axis axis) {
        this.axis = axis;
    }

    public static Separator horizontal() {
        return new Separator(Axis.HORIZONTAL);
    }

    public static Separator vertical() {
        return new Separator(Axis.VERTICAL);
    }

    public Separator label(@Nullable Component label) {
        this.label = label;
        return this;
    }

    @Nullable
    public Component label() {
        return label;
    }

    private boolean hasLabel() {
        return axis == Axis.HORIZONTAL && label != null && !label.getString().isEmpty();
    }

    @Override
    protected Size measure() {
        if (width() > 0 && height() > 0) return new Size(width(), height());
        if (hasLabel()) {
            return new Size(Math.max(width(), TextUtil.font().width(label) + LABEL_GAP * 2 + 16), Math.max(height(), TextUtil.font().lineHeight));
        }
        return axis == Axis.HORIZONTAL ? new Size(Math.max(width(), 1), 3) : new Size(3, Math.max(height(), 1));
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect r = localRect();
        if (!hasLabel()) {
            Painter.separator(g, r, axis);
            return;
        }
        int textW = g.textWidth(label);
        int textX = (r.w() - textW) / 2;
        int left = textX - LABEL_GAP;
        int right = textX + textW + LABEL_GAP;
        if (left > 0) Painter.separator(g, new Rect(r.x(), r.y(), left, r.h()), axis);
        if (right < r.w()) Painter.separator(g, new Rect(r.x() + right, r.y(), r.w() - right, r.h()), axis);
        g.text(label, textX, TextUtil.centerY(r.h()), g.color(isEnabled() ? ColorToken.TEXT_DIM : ColorToken.TEXT_DISABLED));
    }
}
