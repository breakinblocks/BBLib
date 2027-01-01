package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceStyle;
import com.breakinblocks.bblib.ui.util.TextUtil;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

public class Kbd extends Widget {
    private Supplier<Component> text;

    public Kbd(String key) {
        this.text = () -> Component.literal(key);
    }

    public Kbd(Component key) {
        this.text = () -> key;
    }

    public Kbd(KeyMapping mapping) {
        this.text = mapping::getTranslatedKeyMessage;
    }

    public Kbd text(String key) {
        this.text = () -> Component.literal(key);
        return this;
    }

    public Kbd key(KeyMapping mapping) {
        this.text = mapping::getTranslatedKeyMessage;
        return this;
    }

    @Override
    protected Size measure() {
        int w = Math.max(11, TextUtil.font().width(text.get()) + 6);
        return new Size(width() > 0 ? width() : w, height() > 0 ? height() : 11);
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect r = localRect();
        SurfaceStyle.Resolved style = Painter.surface(g, r, SurfaceKind.KBD);
        int color = isEnabled() ? style.textOr(g.color(ColorToken.TEXT)) : g.color(ColorToken.TEXT_DISABLED);
        Component value = text.get();
        int x = (r.w() - g.textWidth(value)) / 2 + style.offsetX();
        g.text(value, x, TextUtil.centerY(r.h()) + style.offsetY(), color, Painter.textShadow(g, style));
    }
}
