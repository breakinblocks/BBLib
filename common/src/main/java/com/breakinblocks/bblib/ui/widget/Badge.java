package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Icons;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceStyle;
import com.breakinblocks.bblib.ui.util.TextUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public class Badge extends Widget {
    public enum Variant {
        DEFAULT,
        PRIMARY,
        SECONDARY,
        OUTLINE,
        DESTRUCTIVE,
        SUCCESS,
        WARNING,
        INFO;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Variant parse(String text) {
            for (Variant variant : values()) {
                if (variant.id().equalsIgnoreCase(text == null ? "" : text.strip())) return variant;
            }
            return DEFAULT;
        }
    }

    private Supplier<Component> text;
    private Variant variant = Variant.DEFAULT;
    @Nullable
    private ResourceLocation icon;
    @Nullable
    private Component hiddenText;

    public Badge(Component text) {
        this.text = () -> text;
    }

    public Badge(Supplier<Component> text) {
        this.text = text;
    }

    public Badge text(Component text) {
        this.text = () -> text;
        return this;
    }

    public Badge text(Supplier<Component> text) {
        this.text = text;
        return this;
    }

    public Badge variant(Variant variant) {
        this.variant = variant == null ? Variant.DEFAULT : variant;
        return this;
    }

    public Variant variant() {
        return variant;
    }

    public Badge icon(@Nullable ResourceLocation icon) {
        this.icon = icon;
        return this;
    }

    @Override
    protected Size measure() {
        int w = 6 + TextUtil.font().width(text.get()) + (icon != null ? 10 : 0);
        return new Size(width() > 0 ? width() : w, height() > 0 ? height() : 11);
    }

    @Override
    @Nullable
    protected List<Component> resolveTooltip() {
        List<Component> lines = super.resolveTooltip();
        return hiddenText != null && (lines == null || lines.isEmpty()) ? List.of(hiddenText) : lines;
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect r = localRect();
        SurfaceStyle.Resolved style = Painter.surface(g, r, SurfaceKind.variant(SurfaceKind.BADGE, variant.id()));
        int color = isEnabled() ? style.textOr(g.color(ColorToken.TEXT)) : g.color(ColorToken.TEXT_DISABLED);
        int iconW = icon != null ? 10 : 0;
        Component label = text.get();
        int room = Math.max(0, r.w() - 4 - iconW);
        int textW = g.textWidth(label);
        hiddenText = textW > room ? label : null;
        if (hiddenText != null) {
            label = g.shorten(label, room);
            textW = g.textWidth(label);
            if (textW == 0 && icon != null) iconW = 8;
        }
        int contentW = textW + iconW;
        int x = (r.w() - contentW) / 2 + style.offsetX();
        int y = style.offsetY();
        if (icon != null) {
            Icons.draw(g, icon, x, y + (r.h() - 8) / 2, 8, color);
            x += 10;
        }
        g.text(label, x, y + TextUtil.centerY(r.h()), color, Painter.textShadow(g, style));
    }
}
