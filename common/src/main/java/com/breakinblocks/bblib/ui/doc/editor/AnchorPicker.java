package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.UiSounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

final class AnchorPicker extends Widget {
    private static final int SPOT = 7;
    private static final int GAP = 1;
    private static final int EXTENT = SPOT * 3 + GAP * 2;

    private final Consumer<String> onPick;
    private int chosen;
    private boolean dimmed;
    private int hovered = -1;

    AnchorPicker(String value, Consumer<String> onPick) {
        this.onPick = onPick;
        this.chosen = Math.max(0, WidgetTypes.ANCHORS.indexOf(value));
        focusable(true);
        tooltip(Component.literal("Where the widget sits in its cell"));
    }

    AnchorPicker dimmed(boolean dimmed) {
        this.dimmed = dimmed;
        return this;
    }

    @Override
    protected Size measure() {
        return new Size(EXTENT + 2, EXTENT + 2);
    }

    private static Rect spot(int index) {
        int column = index % 3;
        int row = index / 3;
        return new Rect(1 + column * (SPOT + GAP), 1 + row * (SPOT + GAP), SPOT, SPOT);
    }

    private static int indexAt(double lx, double ly) {
        for (int i = 0; i < 9; i++) {
            if (spot(i).contains((int) Math.floor(lx), (int) Math.floor(ly))) return i;
        }
        return -1;
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect frame = new Rect(0, 0, EXTENT + 2, EXTENT + 2);
        g.box(frame, g.color(ColorToken.INSET_BG), g.color(ColorToken.BORDER_SOFT));
        for (int i = 0; i < 9; i++) {
            Rect r = spot(i);
            int color;
            if (i == chosen) color = g.color(dimmed ? ColorToken.ACCENT_DIM : ColorToken.ACCENT);
            else if (i == hovered && isHovered()) color = g.color(ColorToken.BUTTON_HOVER);
            else color = g.color(ColorToken.BUTTON_BG);
            g.fill(r, color);
        }
        if (isFocused()) Painter.focusRing(g, frame);
    }

    @Override
    protected void onMouseMoved(double lx, double ly) {
        hovered = indexAt(lx, ly);
    }

    @Override
    protected void onMouseExit() {
        hovered = -1;
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (button != 0) return false;
        requestFocus();
        int index = indexAt(lx, ly);
        if (index < 0) return true;
        pick(index);
        return true;
    }

    private void pick(int index) {
        chosen = index;
        dimmed = false;
        UiSounds.click();
        onPick.accept(WidgetTypes.ANCHORS.get(index));
    }

    @Override
    protected boolean onKeyPressed(int key, int scanCode, int modifiers) {
        int column = chosen % 3;
        int row = chosen / 3;
        switch (key) {
            case InputConstants.KEY_LEFT -> column = Math.max(0, column - 1);
            case InputConstants.KEY_RIGHT -> column = Math.min(2, column + 1);
            case InputConstants.KEY_UP -> row = Math.max(0, row - 1);
            case InputConstants.KEY_DOWN -> row = Math.min(2, row + 1);
            default -> {
                return false;
            }
        }
        if (row * 3 + column != chosen) pick(row * 3 + column);
        return true;
    }
}
