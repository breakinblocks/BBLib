package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;

public class Separator extends Widget {
    private final Axis axis;

    public Separator(Axis axis) {
        this.axis = axis;
    }

    public static Separator horizontal() {
        return new Separator(Axis.HORIZONTAL);
    }

    public static Separator vertical() {
        return new Separator(Axis.VERTICAL);
    }

    @Override
    protected Size measure() {
        if (width() > 0 && height() > 0) return new Size(width(), height());
        return axis == Axis.HORIZONTAL ? new Size(Math.max(width(), 1), 3) : new Size(3, Math.max(height(), 1));
    }

    @Override
    protected void paint(UiGraphics g) {
        Painter.separator(g, localRect(), axis);
    }
}
