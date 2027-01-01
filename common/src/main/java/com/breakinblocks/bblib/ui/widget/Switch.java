package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.anim.AnimatedFloat;
import com.breakinblocks.bblib.ui.anim.Motion;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.util.UiSounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class Switch extends Widget {
    private final AnimatedFloat knob = new AnimatedFloat(Float.NaN);
    @Nullable
    private Supplier<Component> label;
    private BooleanSupplier checked;
    @Nullable
    private Consumer<Boolean> onChange;
    private boolean localValue;
    private int trackWidth = 18;
    private int trackHeight = 10;

    public Switch() {
        this.checked = () -> localValue;
        focusable(true);
    }

    public Switch(Component label) {
        this();
        this.label = () -> label;
    }

    public Switch(Component label, boolean initial, Consumer<Boolean> onChange) {
        this(label);
        this.localValue = initial;
        this.onChange = onChange;
    }

    public Switch label(@Nullable Component label) {
        this.label = label == null ? null : () -> label;
        return this;
    }

    public Switch label(@Nullable Supplier<Component> label) {
        this.label = label;
        return this;
    }

    public Switch checked(BooleanSupplier checked) {
        this.checked = checked;
        return this;
    }

    public Switch initial(boolean value) {
        this.localValue = value;
        return this;
    }

    public Switch bind(BooleanSupplier checked, Consumer<Boolean> onChange) {
        this.checked = checked;
        this.onChange = onChange;
        return this;
    }

    public Switch onChange(Consumer<Boolean> onChange) {
        this.onChange = onChange;
        return this;
    }

    public Switch trackSize(int width, int height) {
        this.trackWidth = Math.max(6, width);
        this.trackHeight = Math.max(4, height);
        return this;
    }

    public boolean isChecked() {
        return checked.getAsBoolean();
    }

    public void setChecked(boolean value) {
        localValue = value;
    }

    public void toggle() {
        boolean next = !isChecked();
        localValue = next;
        UiSounds.click();
        if (onChange != null) onChange.accept(next);
    }

    @Override
    protected Size measure() {
        int labelW = label != null ? 4 + TextUtil.font().width(label.get()) : 0;
        int w = width() > 0 ? width() : trackWidth + labelW;
        int h = height() > 0 ? height() : Math.max(trackHeight, TextUtil.font().lineHeight);
        return new Size(w, h);
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect track = new Rect(0, (height() - trackHeight) / 2, trackWidth, trackHeight);
        float on = Motion.follow(knob, isChecked() ? 1f : 0f, g.theme());
        Painter.switchControl(g, track, on, isHovered(), isEnabled(), false);
        if (isFocused()) {
            Painter.focusRing(g, track);
        }
        if (label != null) {
            int color = isEnabled() ? g.color(ColorToken.TEXT) : g.color(ColorToken.TEXT_DISABLED);
            g.text(label.get(), trackWidth + 4, TextUtil.centerY(height()), color);
        }
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (button != 0) return false;
        requestFocus();
        toggle();
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int scanCode, int modifiers) {
        if (key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            toggle();
            return true;
        }
        return false;
    }
}
