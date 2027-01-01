package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Icons;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceState;
import com.breakinblocks.bblib.ui.style.SurfaceStyle;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.util.UiSounds;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class Stepper extends Widget {
    private static final int CIRCLE = 12;
    private static final int LABEL_GAP = 3;

    private final List<Component> steps = new ArrayList<>();
    private IntSupplier current = () -> 0;
    @Nullable
    private IntConsumer onStepClicked;
    private double mouseX = -1;
    private double mouseY = -1;

    public Stepper() {
    }

    public Stepper(List<Component> steps) {
        steps(steps);
    }

    public Stepper steps(List<Component> steps) {
        this.steps.clear();
        this.steps.addAll(steps);
        return this;
    }

    public Stepper current(int index) {
        this.current = () -> index;
        return this;
    }

    public Stepper current(IntSupplier index) {
        this.current = index;
        return this;
    }

    public Stepper onStepClicked(@Nullable IntConsumer handler) {
        this.onStepClicked = handler;
        return this;
    }

    public int currentStep() {
        return current.getAsInt();
    }

    @Override
    protected Size measure() {
        int h = CIRCLE + LABEL_GAP + TextUtil.font().lineHeight;
        int w = Math.max(1, steps.size()) * 64;
        return new Size(width() > 0 ? width() : w, height() > 0 ? height() : h);
    }

    private int columnWidth() {
        return steps.isEmpty() ? 0 : width() / steps.size();
    }

    private int stepAt(double lx, double ly) {
        int col = columnWidth();
        if (col <= 0 || lx < 0 || ly < 0 || ly >= height()) return -1;
        int index = (int) (lx / col);
        if (index < 0 || index >= steps.size()) return -1;
        int cx = index * col + col / 2;
        boolean onCircle = Math.abs(lx - cx) <= CIRCLE / 2.0 && ly < CIRCLE;
        boolean onLabel = ly >= CIRCLE + LABEL_GAP && Math.abs(lx - cx) <= TextUtil.font().width(steps.get(index)) / 2.0 + 2;
        return onCircle || onLabel ? index : -1;
    }

    @Override
    protected void onMouseMoved(double lx, double ly) {
        mouseX = lx;
        mouseY = ly;
    }

    @Override
    @Nullable
    public CursorType cursor() {
        return onStepClicked != null && isHovered() && stepAt(mouseX, mouseY) >= 0 ? CursorType.HAND : null;
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (button != 0 || onStepClicked == null) return false;
        int index = stepAt(lx, ly);
        if (index < 0) return false;
        UiSounds.click();
        onStepClicked.accept(index);
        return true;
    }

    @Override
    protected void paint(UiGraphics g) {
        int count = steps.size();
        if (count == 0) return;
        int col = columnWidth();
        int now = current.getAsInt();
        int hovered = isHovered() && onStepClicked != null ? stepAt(mouseX, mouseY) : -1;
        int lineY = (CIRCLE - 2) / 2;
        for (int i = 0; i < count - 1; i++) {
            int from = i * col + col / 2 + CIRCLE / 2 + 2;
            int to = (i + 1) * col + col / 2 - CIRCLE / 2 - 2;
            if (to <= from) continue;
            int flags = i < now ? SurfaceState.SELECTED : SurfaceState.NONE;
            Painter.surface(g, new Rect(from, lineY, to - from, 2), SurfaceKind.STEP_LINE, flags);
        }
        for (int i = 0; i < count; i++) {
            int cx = i * col + col / 2;
            Rect circle = new Rect(cx - CIRCLE / 2, 0, CIRCLE, CIRCLE);
            boolean done = i < now;
            boolean active = i == now;
            int flags = SurfaceState.of(isEnabled(), hovered == i, false, active, false);
            String kind = done ? SurfaceKind.variant(SurfaceKind.STEP, "done") : SurfaceKind.STEP;
            SurfaceStyle.Resolved style = Painter.surface(g, circle, kind, done ? flags & ~SurfaceState.SELECTED : flags);
            int fg = style.textOr(g.color(ColorToken.TEXT));
            if (done) {
                Icons.draw(g, Icons.CHECK, circle.x() + (CIRCLE - 8) / 2, circle.y() + (CIRCLE - 8) / 2, 8, fg);
            } else {
                g.centeredText(Integer.toString(i + 1), circle.centerX() + style.offsetX(), circle.y() + TextUtil.centerY(CIRCLE) + style.offsetY(), fg, Painter.textShadow(g, style));
            }
            ColorToken token = !isEnabled() ? ColorToken.TEXT_DISABLED : active ? ColorToken.TEXT : ColorToken.TEXT_DIM;
            String label = g.fit(steps.get(i), Math.max(8, col - 4));
            g.centeredText(label, cx, CIRCLE + LABEL_GAP, g.color(token), g.theme().textShadow());
        }
    }
}
