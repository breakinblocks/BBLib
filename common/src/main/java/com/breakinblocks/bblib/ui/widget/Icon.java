package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Icons;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntSupplier;

public class Icon extends Widget {
    private ResourceLocation sprite;
    private int size = 8;
    private ColorToken colorToken = ColorToken.TEXT;
    @Nullable
    private IntSupplier color;

    public Icon(ResourceLocation sprite) {
        this.sprite = sprite;
    }

    public Icon sprite(ResourceLocation sprite) {
        this.sprite = sprite;
        return this;
    }

    public ResourceLocation sprite() {
        return sprite;
    }

    public Icon iconSize(int size) {
        this.size = Math.max(1, size);
        return this;
    }

    public int iconSize() {
        return size;
    }

    public Icon colorToken(ColorToken token) {
        this.colorToken = token;
        this.color = null;
        return this;
    }

    public Icon color(int argb) {
        this.color = () -> argb;
        return this;
    }

    public Icon color(IntSupplier argb) {
        this.color = argb;
        return this;
    }

    @Override
    protected Size measure() {
        return new Size(size, size);
    }

    @Override
    protected void paint(UiGraphics g) {
        int tint;
        if (!isEnabled()) {
            tint = g.color(ColorToken.TEXT_DISABLED);
        } else {
            tint = color != null ? color.getAsInt() : g.color(colorToken);
        }
        int x = (width() - size) / 2;
        int y = (height() - size) / 2;
        Icons.draw(g, sprite, x, y, size, tint);
    }
}
