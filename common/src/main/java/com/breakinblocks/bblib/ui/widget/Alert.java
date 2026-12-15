package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Axis;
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
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public class Alert extends Widget {
    public enum Variant {
        DEFAULT,
        INFO,
        SUCCESS,
        WARNING,
        DESTRUCTIVE;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Variant parse(String text) {
            for (Variant variant : values()) {
                if (variant.id().equalsIgnoreCase(text == null ? "" : text.strip())) return variant;
            }
            return DEFAULT;
        }

        public ColorToken token() {
            return switch (this) {
                case INFO -> ColorToken.INFO;
                case SUCCESS -> ColorToken.POSITIVE;
                case WARNING -> ColorToken.WARNING;
                case DESTRUCTIVE -> ColorToken.DESTRUCTIVE;
                default -> ColorToken.TEXT;
            };
        }

        public ResourceLocation defaultIcon() {
            return switch (this) {
                case SUCCESS -> Icons.CHECK;
                case WARNING -> Icons.WARNING;
                case DESTRUCTIVE -> Icons.ERROR;
                default -> Icons.INFO;
            };
        }
    }

    private static final int PAD = 5;
    private static final int ICON = 8;
    private static final int GAP = 5;

    private Supplier<Component> title;
    @Nullable
    private Supplier<Component> description;
    private Variant variant = Variant.DEFAULT;
    @Nullable
    private ResourceLocation icon;
    private boolean showIcon = true;

    public Alert(Component title) {
        this.title = () -> title;
    }

    public Alert(Component title, Component description) {
        this(title);
        this.description = () -> description;
    }

    public Alert title(Component title) {
        this.title = () -> title;
        return this;
    }

    public Alert title(Supplier<Component> title) {
        this.title = title;
        return this;
    }

    public Alert description(@Nullable Component description) {
        this.description = description == null ? null : () -> description;
        return this;
    }

    public Alert description(@Nullable Supplier<Component> description) {
        this.description = description;
        return this;
    }

    public Alert variant(Variant variant) {
        this.variant = variant == null ? Variant.DEFAULT : variant;
        return this;
    }

    public Variant variant() {
        return variant;
    }

    public Alert icon(@Nullable ResourceLocation icon) {
        this.icon = icon;
        return this;
    }

    public Alert showIcon(boolean show) {
        this.showIcon = show;
        return this;
    }

    private int textLeft() {
        return PAD + (showIcon ? ICON + GAP : 0);
    }

    private int textWidth(int totalWidth) {
        return Math.max(8, totalWidth - textLeft() - PAD);
    }

    private List<FormattedCharSequence> descriptionLines(int totalWidth) {
        if (description == null) return List.of();
        Component value = description.get();
        if (value == null || value.getString().isEmpty()) return List.of();
        return TextUtil.font().split(value, textWidth(totalWidth));
    }

    public int measureHeight(int totalWidth) {
        int lineHeight = TextUtil.font().lineHeight;
        int h = PAD * 2 + lineHeight;
        int lines = descriptionLines(totalWidth).size();
        if (lines > 0) h += 2 + lines * lineHeight;
        return h;
    }

    @Override
    public int measureAlong(Axis axis, int crossSize) {
        return axis == Axis.VERTICAL && crossSize > 0 ? measureHeight(crossSize) : 0;
    }

    @Override
    protected Size measure() {
        if (width() > 0) return new Size(width(), height() > 0 ? height() : measureHeight(width()));
        var font = TextUtil.font();
        int w = font.width(title.get());
        if (description != null) w = Math.max(w, font.width(description.get()));
        int total = Math.min(220, w + textLeft() + PAD);
        return new Size(total, height() > 0 ? height() : measureHeight(total));
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect r = localRect();
        SurfaceStyle.Resolved style = Painter.surface(g, r, SurfaceKind.variant(SurfaceKind.ALERT, variant.id()));
        boolean shadow = Painter.textShadow(g, style);
        int titleColor = isEnabled() ? style.textOr(g.color(ColorToken.TEXT_TITLE)) : g.color(ColorToken.TEXT_DISABLED);
        int ox = style.offsetX();
        int oy = style.offsetY();
        if (showIcon) {
            ResourceLocation sprite = icon != null ? icon : variant.defaultIcon();
            Icons.draw(g, sprite, PAD + ox, PAD + oy, ICON, g.color(variant.token()));
        }
        int left = textLeft() + ox;
        int y = PAD + oy;
        g.text(title.get(), left, y, titleColor, shadow);
        y += TextUtil.font().lineHeight + 2;
        int dim = isEnabled() ? g.color(ColorToken.TEXT_DIM) : g.color(ColorToken.TEXT_DISABLED);
        for (FormattedCharSequence line : descriptionLines(r.w())) {
            g.text(line, left, y, dim, shadow);
            y += TextUtil.font().lineHeight;
        }
    }
}
