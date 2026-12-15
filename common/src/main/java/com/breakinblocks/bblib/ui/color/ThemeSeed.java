package com.breakinblocks.bblib.ui.color;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public record ThemeSeed(int background, int foreground, int primary, @Nullable Integer destructive, @Nullable Integer positive,
                        @Nullable Integer warning, @Nullable Theme.Style style, @Nullable Integer radius) {
    public static ThemeSeed of(int background, int foreground, int primary) {
        return new ThemeSeed(background, foreground, primary, null, null, null, null, null);
    }

    public ThemeSeed style(Theme.Style newStyle) {
        return new ThemeSeed(background, foreground, primary, destructive, positive, warning, newStyle, radius);
    }

    public ThemeSeed radius(int newRadius) {
        return new ThemeSeed(background, foreground, primary, destructive, positive, warning, style, newRadius);
    }

    public ThemeSeed status(int newDestructive, int newPositive, int newWarning) {
        return new ThemeSeed(background, foreground, primary, newDestructive, newPositive, newWarning, style, radius);
    }

    public boolean isDark() {
        return Colors.luminance(background) < 128;
    }

    public Theme build(ResourceLocation id) {
        Theme.Builder builder = Theme.builder(id);
        apply(builder);
        return builder.build();
    }

    public Theme.Builder apply(Theme.Builder b) {
        int bg = background;
        int fg = foreground;
        boolean dark = isDark();
        int alpha = Colors.alpha(bg);
        int panel = keepAlpha(mix(bg, fg, 0.04f), alpha);
        int inset = keepAlpha(dark ? mix(bg, Colors.BLACK, 0.35f) : mix(bg, fg, 0.06f), alpha);
        int borderSoft = mix(bg, fg, 0.16f);
        int dim = mix(fg, bg, 0.4f);
        int accentDim = mix(Colors.opaque(bg), primary, 0.35f);
        int buttonBg = keepAlpha(mix(bg, fg, 0.07f), alpha);
        int buttonHover = keepAlpha(mix(bg, fg, 0.13f), Math.max(alpha, 0xE0));
        int neg = destructive != null ? destructive : dark ? 0xFFE05858 : 0xFFC93030;
        int pos = positive != null ? positive : dark ? 0xFF58E07E : 0xFF2E9D52;
        int warn = warning != null ? warning : dark ? 0xFFE0B458 : 0xFFB8860B;
        b.color(ColorToken.WINDOW_BG, bg)
                .color(ColorToken.PANEL_BG, panel)
                .color(ColorToken.INSET_BG, inset)
                .color(ColorToken.HEADER_BG, keepAlpha(mix(bg, primary, 0.18f), Math.max(alpha, 0xE0)))
                .color(ColorToken.BORDER_OUT, mix(Colors.opaque(bg), fg, 0.35f))
                .color(ColorToken.BORDER_IN, dark ? Colors.BLACK : mix(Colors.opaque(bg), fg, 0.15f))
                .color(ColorToken.BORDER_SOFT, borderSoft)
                .color(ColorToken.TEXT, fg)
                .color(ColorToken.TEXT_DIM, dim)
                .color(ColorToken.TEXT_TITLE, fg)
                .color(ColorToken.TEXT_DISABLED, mix(fg, bg, 0.62f))
                .color(ColorToken.ACCENT, primary)
                .color(ColorToken.ACCENT_DIM, accentDim)
                .color(ColorToken.POSITIVE, pos)
                .color(ColorToken.WARNING, warn)
                .color(ColorToken.NEGATIVE, neg)
                .color(ColorToken.HOVER, Colors.withAlpha(fg, dark ? 0x1C : 0x16))
                .color(ColorToken.SELECTED, Colors.withAlpha(primary, 0x46))
                .color(ColorToken.FOCUS, primary)
                .color(ColorToken.BUTTON_BG, buttonBg)
                .color(ColorToken.BUTTON_HOVER, buttonHover)
                .color(ColorToken.BUTTON_DISABLED, keepAlpha(mix(bg, fg, 0.03f), alpha))
                .color(ColorToken.SCROLL_TRACK, Colors.withAlpha(fg, 0x18))
                .color(ColorToken.SCROLL_THUMB, mix(Colors.opaque(bg), fg, 0.35f))
                .color(ColorToken.SLOT_BG, inset)
                .color(ColorToken.SLOT_BORDER, borderSoft)
                .color(ColorToken.TOOLTIP_BG, 0xF0100010)
                .color(ColorToken.TOOLTIP_BORDER, accentDim)
                .color(ColorToken.OVERLAY_DIM, dark ? 0xA0000000 : 0x80202020)
                .color(ColorToken.PROGRESS_BG, inset)
                .color(ColorToken.PROGRESS_FILL, primary)
                .color(ColorToken.PROGRESS_EDGE, Colors.lighten(primary, 0.3f))
                .color(ColorToken.GRAPH_LINE, primary)
                .color(ColorToken.GRAPH_FILL, accentDim)
                .color(ColorToken.TITLE_BAR, panel)
                .color(ColorToken.TITLE_BAR_ACTIVE, keepAlpha(mix(bg, fg, 0.08f), Math.max(alpha, 0xE0)))
                .color(ColorToken.RESIZE_GRIP, borderSoft)
                .color(ColorToken.PRIMARY, primary)
                .color(ColorToken.PRIMARY_FG, Colors.contrastText(primary))
                .color(ColorToken.SECONDARY, buttonBg)
                .color(ColorToken.SECONDARY_FG, fg)
                .color(ColorToken.MUTED, keepAlpha(mix(bg, fg, 0.06f), alpha))
                .color(ColorToken.MUTED_FG, dim)
                .color(ColorToken.DESTRUCTIVE, neg)
                .color(ColorToken.DESTRUCTIVE_FG, Colors.contrastText(neg))
                .color(ColorToken.BORDER, borderSoft)
                .color(ColorToken.INPUT, mix(Colors.opaque(bg), fg, 0.2f))
                .color(ColorToken.RING, primary)
                .color(ColorToken.SHADOW, dark ? 0xC0000000 : 0x40000000)
                .color(ColorToken.HIGHLIGHT, dark ? 0x1CFFFFFF : 0x90FFFFFF)
                .color(ColorToken.CARD, panel)
                .color(ColorToken.CARD_FG, fg)
                .color(ColorToken.POPOVER, keepAlpha(mix(bg, fg, 0.03f), Math.max(alpha, 0xF0)))
                .color(ColorToken.POPOVER_FG, fg)
                .color(ColorToken.LINK, dark ? Colors.lighten(primary, 0.15f) : Colors.darken(primary, 0.1f))
                .color(ColorToken.SKELETON, keepAlpha(mix(bg, fg, 0.1f), alpha));
        b.flag(Theme.TEXT_SHADOW, false);
        if (style != null) b.style(style);
        if (radius != null) b.metric(Theme.RADIUS, radius);
        return b;
    }

    private static int mix(int a, int b, float t) {
        return Colors.lerp(t, a, b);
    }

    private static int keepAlpha(int color, int alpha) {
        return Colors.withAlpha(color, alpha);
    }

    public static ThemeSeed fromJson(JsonObject json) {
        int bg = Colors.parse(string(json, "background"), 0xFF16191C);
        int fg = Colors.parse(string(json, "foreground"), Colors.luminance(bg) < 128 ? 0xFFE4E9EC : 0xFF1C1F23);
        int primary = Colors.parse(string(json, "primary"), 0xFF35F1D7);
        Integer destructive = json.has("destructive") ? Colors.parse(string(json, "destructive"), 0xFFE05858) : null;
        Integer positive = json.has("positive") ? Colors.parse(string(json, "positive"), 0xFF58E07E) : null;
        Integer warning = json.has("warning") ? Colors.parse(string(json, "warning"), 0xFFE0B458) : null;
        Theme.Style style = null;
        if (json.has("style")) {
            try {
                style = Theme.Style.valueOf(string(json, "style").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                style = null;
            }
        }
        Integer radius = json.has("radius") ? json.get("radius").getAsInt() : null;
        return new ThemeSeed(bg, fg, primary, destructive, positive, warning, style, radius);
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("background", Colors.toHex(background));
        json.addProperty("foreground", Colors.toHex(foreground));
        json.addProperty("primary", Colors.toHex(primary));
        if (destructive != null) json.addProperty("destructive", Colors.toHex(destructive));
        if (positive != null) json.addProperty("positive", Colors.toHex(positive));
        if (warning != null) json.addProperty("warning", Colors.toHex(warning));
        if (style != null) json.addProperty("style", style.name().toLowerCase(Locale.ROOT));
        if (radius != null) json.addProperty("radius", radius);
        return json;
    }

    private static String string(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsString() : null;
    }
}
