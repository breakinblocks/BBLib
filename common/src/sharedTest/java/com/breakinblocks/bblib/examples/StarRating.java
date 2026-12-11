package com.breakinblocks.bblib.examples;

import com.breakinblocks.bblib.math.MathUtil;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.UiSounds;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class StarRating extends Widget {
    private static final int STAR = 9;
    private static final int GAP = 2;

    private final int max;
    private IntSupplier value = () -> 0;
    private IntConsumer onChange = v -> {
    };
    private int hoveredStar;

    public StarRating(int max) {
        this.max = max;
        tooltip(() -> List.of(Component.literal((hoveredStar > 0 ? hoveredStar : value.getAsInt()) + " / " + max)));
    }

    public StarRating bind(IntSupplier value, IntConsumer onChange) {
        this.value = value;
        this.onChange = onChange;
        return this;
    }

    @Override
    protected Size measure() {
        return new Size(max * STAR + (max - 1) * GAP, STAR);
    }

    @Override
    @Nullable
    public CursorType cursor() {
        return isEnabled() ? CursorType.HAND : null;
    }

    private int starAt(double lx) {
        return MathUtil.clamp((int) (lx / (STAR + GAP)) + 1, 1, max);
    }

    private void set(int stars) {
        int clamped = MathUtil.clamp(stars, 0, max);
        if (clamped == value.getAsInt()) return;
        onChange.accept(clamped);
        UiSounds.click();
    }

    @Override
    protected void onMouseMoved(double lx, double ly) {
        hoveredStar = isEnabled() ? starAt(lx) : 0;
    }

    @Override
    protected void onMouseExit() {
        hoveredStar = 0;
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (button != 0) return false;
        int star = starAt(lx);
        set(star == value.getAsInt() ? 0 : star);
        return true;
    }

    @Override
    protected boolean onMouseScrolled(double lx, double ly, double scrollX, double scrollY) {
        if (scrollY == 0) return false;
        set(value.getAsInt() + (scrollY > 0 ? 1 : -1));
        return true;
    }

    @Override
    protected void paint(UiGraphics g) {
        int shown = hoveredStar > 0 ? hoveredStar : value.getAsInt();
        int lit = g.color(!isEnabled() ? ColorToken.TEXT_DISABLED : hoveredStar > 0 ? ColorToken.ACCENT_DIM : ColorToken.ACCENT);
        int unlit = g.color(ColorToken.BORDER_SOFT);
        int top = (height() - STAR) / 2;
        for (int i = 0; i < max; i++) {
            int x = i * (STAR + GAP);
            int color = i < shown ? lit : unlit;
            for (int row = 0; row < STAR; row++) {
                int half = STAR / 2 - Math.abs(row - STAR / 2);
                g.hLine(x + STAR / 2 - half, x + STAR / 2 + half, top + row, color);
            }
        }
    }
}
