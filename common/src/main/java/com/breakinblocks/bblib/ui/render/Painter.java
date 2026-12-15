package com.breakinblocks.bblib.ui.render;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.color.Colors;
import com.breakinblocks.bblib.ui.color.Skin;
import com.breakinblocks.bblib.ui.color.Theme;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Anchor;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.style.CornerMode;
import com.breakinblocks.bblib.ui.style.ShadowSpec;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceState;
import com.breakinblocks.bblib.ui.style.SurfaceStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.Util;

public final class Painter {
    public static final int Z_CONTENT = 0;
    public static final int Z_FLOATING = 250;
    public static final int Z_OVERLAY = 300;
    public static final int Z_TOOLTIP = 400;

    public record ButtonState(boolean enabled, boolean hovered, boolean pressed, boolean selected, boolean focused) {
        public static final ButtonState IDLE = new ButtonState(true, false, false, false, false);

        public int flags() {
            return SurfaceState.of(enabled, hovered, pressed, selected, focused);
        }
    }

    private Painter() {
    }

    private static boolean useSkin(UiGraphics g, String key) {
        Skin skin = g.theme().skin();
        return skin != null && skin.has(key);
    }

    private static ResourceLocation skinSprite(UiGraphics g, String key) {
        Skin skin = g.theme().skin();
        return skin == null ? null : skin.sprite(key);
    }

    public static SurfaceStyle.Resolved style(UiGraphics g, String kind, int flags) {
        return g.theme().resolved(kind, flags);
    }

    public static SurfaceStyle.Resolved surface(UiGraphics g, Rect r, String kind) {
        return surface(g, r, kind, SurfaceState.NONE);
    }

    public static SurfaceStyle.Resolved surface(UiGraphics g, Rect r, String kind, int flags) {
        SurfaceStyle.Resolved style = g.theme().resolved(kind, flags);
        draw(g, r, style);
        return style;
    }

    public static SurfaceStyle.Resolved surface(UiGraphics g, Rect r, String kind, int flags, float hover) {
        if (hover <= 0.001f || hover >= 0.999f) {
            return surface(g, r, kind, hover >= 0.999f ? flags | SurfaceState.HOVER : flags & ~SurfaceState.HOVER);
        }
        Theme theme = g.theme();
        SurfaceStyle.Resolved base = theme.resolved(kind, flags & ~SurfaceState.HOVER);
        SurfaceStyle.Resolved hot = theme.resolved(kind, flags | SurfaceState.HOVER);
        SurfaceStyle.Resolved mixed = blend(base, hot, hover);
        draw(g, r, mixed);
        return mixed;
    }

    public static SurfaceStyle.Resolved blend(SurfaceStyle.Resolved a, SurfaceStyle.Resolved b, float t) {
        if (t <= 0f) return a;
        if (t >= 1f) return b;
        SurfaceStyle.Resolved pick = t < 0.5f ? a : b;
        return new SurfaceStyle.Resolved(
                blendPaint(a.fill(), b.fill(), t), pick.pattern(),
                Colors.lerp(t, a.tint(), b.tint()), lerpColor(a.border(), b.border(), t), pick.borderWidth(),
                lerpColor(a.innerBorder(), b.innerBorder(), t), lerpColor(a.bevelLight(), b.bevelLight(), t), lerpColor(a.bevelDark(), b.bevelDark(), t),
                lerpColor(a.highlight(), b.highlight(), t), lerpColor(a.lowlight(), b.lowlight(), t),
                pick.corners(), pick.mode(), pick.shadow(), pick.shadowColor(), pick.ring(), pick.ringWidth(), pick.ringOffset(),
                Math.round(Mth.lerp(t, a.offsetX(), b.offsetX())), Math.round(Mth.lerp(t, a.offsetY(), b.offsetY())),
                Mth.lerp(t, a.opacity(), b.opacity()), a.hasText() || b.hasText(),
                a.hasText() && b.hasText() ? Colors.lerp(t, a.text(), b.text()) : pick.text(), pick.textShadow(), pick.sprite(), pick.glint());
    }

    private static int lerpColor(int a, int b, float t) {
        if (a == b) return a;
        if (Colors.alpha(a) == 0) return Colors.multiplyAlpha(b, t);
        if (Colors.alpha(b) == 0) return Colors.multiplyAlpha(a, 1f - t);
        return Colors.lerp(t, a, b);
    }

    private static Paint blendPaint(Paint a, Paint b, float t) {
        if (a instanceof Paint.Solid sa && b instanceof Paint.Solid sb) {
            return Paint.solid(lerpColor(sa.color(), sb.color(), t));
        }
        if (a == null && b instanceof Paint.Solid sb) return Paint.solid(Colors.multiplyAlpha(sb.color(), t));
        if (b == null && a instanceof Paint.Solid sa) return Paint.solid(Colors.multiplyAlpha(sa.color(), 1f - t));
        return t < 0.5f ? a : b;
    }

    public static void draw(UiGraphics g, Rect r, SurfaceStyle.Resolved s) {
        if (r.isEmpty()) return;
        Rect box = r.offset(s.offsetX(), s.offsetY());
        if (s.sprite() != null) {
            g.sprite(s.sprite(), box);
            return;
        }
        boolean faded = s.opacity() < 1f;
        if (faded) g.pushAlpha(s.opacity());
        Corners c = s.corners();
        CornerMode m = s.mode();
        ShadowSpec shadow = s.shadow();
        if (shadow != null) {
            Shapes.shadow(g, box, c, m, shadow.x(), shadow.y(), shadow.blur(), shadow.spread(), s.shadowColor());
        }
        int bw = s.borderWidth();
        if (bw > 0 && Colors.alpha(s.border()) > 0) {
            Shapes.ring(g, box, c, m, bw, Paint.solid(s.border()));
        }
        Rect inner = bw > 0 ? box.inset(bw) : box;
        Corners ci = bw > 0 ? c.shrink(bw) : c;
        Rect bevelRect = inner;
        Corners bevelCorners = ci;
        if (Colors.alpha(s.innerBorder()) > 0) {
            Shapes.ring(g, inner, ci, m, 1, Paint.solid(s.innerBorder()));
            inner = inner.inset(1);
            ci = ci.shrink(1);
        }
        if (s.fill() != null) Shapes.fill(g, inner, ci, m, s.fill());
        if (s.pattern() != null) Shapes.fill(g, inner, ci, m, s.pattern());
        if (Colors.alpha(s.tint()) > 0) Shapes.fill(g, inner, ci, m, Paint.solid(s.tint()));
        if (Colors.alpha(s.bevelLight()) > 0 || Colors.alpha(s.bevelDark()) > 0) {
            bevel(g, bevelRect, bevelCorners, s.bevelLight(), s.bevelDark());
        }
        if (Colors.alpha(s.highlight()) > 0) Shapes.edgeLine(g, inner, ci, m, true, s.highlight());
        if (Colors.alpha(s.lowlight()) > 0) Shapes.edgeLine(g, inner, ci, m, false, s.lowlight());
        if (s.glint()) Shapes.glint(g, inner, ci, m, g.theme().color(ColorToken.GLINT), Util.getMillis());
        if (s.ringWidth() > 0 && Colors.alpha(s.ring()) > 0) {
            Rect ringRect = box.grow(s.ringOffset());
            Corners ringCorners = c.isSquare() ? c : c.shrink(-s.ringOffset());
            Shapes.ring(g, ringRect, ringCorners, m, s.ringWidth(), Paint.solid(s.ring()));
        }
        if (faded) g.popAlpha();
    }

    private static void bevel(UiGraphics g, Rect r, Corners c, int light, int dark) {
        if (r.isEmpty()) return;
        if (c.isSquare()) {
            g.bevel(r, light, dark);
            return;
        }
        g.fill(r.x() + c.topLeft(), r.y(), r.right() - c.topRight(), r.y() + 1, light);
        g.fill(r.x(), r.y() + c.topLeft(), r.x() + 1, r.bottom() - c.bottomLeft(), light);
        g.fill(r.x() + c.bottomLeft(), r.bottom() - 1, r.right() - c.bottomRight(), r.bottom(), dark);
        g.fill(r.right() - 1, r.y() + c.topRight(), r.right(), r.bottom() - c.bottomRight(), dark);
    }

    public static void outlineShape(UiGraphics g, Rect r, String kind, int flags, int color) {
        SurfaceStyle.Resolved s = g.theme().resolved(kind, flags);
        Shapes.ring(g, r.offset(s.offsetX(), s.offsetY()), s.corners(), s.mode(), 1, Paint.solid(color));
    }

    public static int textColor(UiGraphics g, String kind, int flags, int fallback) {
        return g.theme().resolved(kind, flags).textOr(fallback);
    }

    public static boolean textShadow(UiGraphics g, SurfaceStyle.Resolved style) {
        return style.textShadow() != null ? style.textShadow() : g.theme().textShadow();
    }

    public static Rect contentRect(UiGraphics g, Rect r, String kind, int flags) {
        SurfaceStyle.Resolved s = g.theme().resolved(kind, flags);
        return r.offset(s.offsetX(), s.offsetY()).inset(s.contentInset());
    }

    public static void window(UiGraphics g, Rect r) {
        if (r.isEmpty()) return;
        if (useSkin(g, Skin.WINDOW)) {
            g.sprite(skinSprite(g, Skin.WINDOW), r);
            return;
        }
        surface(g, r, SurfaceKind.WINDOW);
    }

    public static void panel(UiGraphics g, Rect r) {
        if (r.isEmpty()) return;
        if (useSkin(g, Skin.PANEL)) {
            g.sprite(skinSprite(g, Skin.PANEL), r);
            return;
        }
        surface(g, r, SurfaceKind.PANEL);
    }

    public static void card(UiGraphics g, Rect r) {
        if (r.isEmpty()) return;
        if (useSkin(g, Skin.PANEL)) {
            g.sprite(skinSprite(g, Skin.PANEL), r);
            return;
        }
        surface(g, r, SurfaceKind.CARD);
    }

    public static void popover(UiGraphics g, Rect r) {
        if (r.isEmpty()) return;
        if (useSkin(g, Skin.WINDOW)) {
            g.sprite(skinSprite(g, Skin.WINDOW), r);
            return;
        }
        surface(g, r, SurfaceKind.POPOVER);
    }

    public static void panelHeader(UiGraphics g, Rect panelRect, Component header) {
        Theme theme = g.theme();
        int h = theme.headerHeight();
        Rect band = panelRect.inset(1).topPart(h);
        int color = theme.color(ColorToken.TEXT_TITLE);
        if (useSkin(g, Skin.HEADER)) {
            g.sprite(skinSprite(g, Skin.HEADER), band);
        } else {
            color = surface(g, band, SurfaceKind.HEADER).textOr(color);
        }
        String text = g.headerText(header, band.w() - 6);
        g.text(text, band.x() + 3, band.y() + (h - 7) / 2, color, theme.textShadow());
    }

    public static void inset(UiGraphics g, Rect r) {
        if (r.isEmpty()) return;
        if (useSkin(g, Skin.INSET)) {
            g.sprite(skinSprite(g, Skin.INSET), r);
            return;
        }
        surface(g, r, SurfaceKind.INSET);
    }

    public static void slot(UiGraphics g, int x, int y) {
        slot(g, x, y, g.theme().slotSize());
    }

    public static void slot(UiGraphics g, int x, int y, int size) {
        Rect r = new Rect(x, y, size, size);
        if (useSkin(g, Skin.SLOT)) {
            g.sprite(skinSprite(g, Skin.SLOT), r);
            return;
        }
        surface(g, r, SurfaceKind.SLOT);
    }

    public static void button(UiGraphics g, Rect r, ButtonState state) {
        button(g, r, state, SurfaceKind.BUTTON);
    }

    public static SurfaceStyle.Resolved button(UiGraphics g, Rect r, ButtonState state, String kind) {
        return button(g, r, state, kind, state.hovered() ? 1f : 0f);
    }

    public static SurfaceStyle.Resolved button(UiGraphics g, Rect r, ButtonState state, String kind, float hover) {
        return button(g, r, state, kind, hover, Corners.ALL);
    }

    public static SurfaceStyle.Resolved button(UiGraphics g, Rect r, ButtonState state, String kind, float hover, int cornerMask) {
        Theme theme = g.theme();
        if (r.isEmpty()) return theme.resolved(kind, state.flags());
        if (kind.equals(SurfaceKind.BUTTON) || kind.equals(SurfaceKind.TAB)) {
            String key = !state.enabled() ? Skin.BUTTON_DISABLED
                    : state.selected() && useSkin(g, Skin.BUTTON_SELECTED) ? Skin.BUTTON_SELECTED
                    : state.hovered() || state.focused() ? Skin.BUTTON_HOVER
                    : Skin.BUTTON;
            if (useSkin(g, key)) {
                g.sprite(skinSprite(g, key), r);
                if (state.selected() && !useSkin(g, Skin.BUTTON_SELECTED)) {
                    g.outline(r, theme.color(ColorToken.ACCENT));
                }
                return theme.resolved(kind, state.flags());
            }
        }
        int flags = state.flags();
        if (cornerMask != Corners.ALL) {
            SurfaceStyle.Resolved masked = theme.resolved(kind, flags).withCornerMask(cornerMask);
            draw(g, r, masked);
            return masked;
        }
        if (hover > 0f && hover < 1f && state.enabled() && !state.pressed()) {
            return surface(g, r, kind, flags, hover);
        }
        return surface(g, r, kind, flags);
    }

    public static int buttonTextColor(UiGraphics g, ButtonState state) {
        return buttonTextColor(g, state, SurfaceKind.BUTTON);
    }

    public static int buttonTextColor(UiGraphics g, ButtonState state, String kind) {
        Theme theme = g.theme();
        SurfaceStyle.Resolved s = theme.resolved(kind, state.flags());
        if (s.hasText()) return s.text();
        if (!state.enabled()) return theme.color(ColorToken.TEXT_DISABLED);
        if (state.selected()) return theme.color(ColorToken.ACCENT);
        return theme.color(ColorToken.TEXT);
    }

    public static boolean buttonTextShadow(UiGraphics g, ButtonState state, String kind) {
        return textShadow(g, g.theme().resolved(kind, state.flags()));
    }

    public static void scrollbar(UiGraphics g, Rect track, float position, float thumbFraction, Axis axis, boolean hovered) {
        if (track.isEmpty()) return;
        if (useSkin(g, Skin.SCROLL_TRACK)) {
            g.sprite(skinSprite(g, Skin.SCROLL_TRACK), track);
        } else {
            surface(g, track, SurfaceKind.SCROLL_TRACK);
        }
        Rect thumb = thumbRect(track, position, thumbFraction, axis);
        if (useSkin(g, Skin.SCROLL_THUMB)) {
            g.sprite(skinSprite(g, Skin.SCROLL_THUMB), thumb);
        } else {
            surface(g, thumb, SurfaceKind.SCROLL_THUMB, hovered ? SurfaceState.HOVER : SurfaceState.NONE);
        }
    }

    public static Rect thumbRect(Rect track, float position, float thumbFraction, Axis axis) {
        position = Mth.clamp(position, 0f, 1f);
        thumbFraction = Mth.clamp(thumbFraction, 0f, 1f);
        if (axis == Axis.VERTICAL) {
            int thumbH = Math.max(8, Math.round(track.h() * thumbFraction));
            thumbH = Math.min(thumbH, track.h());
            int thumbY = track.y() + Math.round((track.h() - thumbH) * position);
            return new Rect(track.x(), thumbY, track.w(), thumbH);
        }
        int thumbW = Math.max(8, Math.round(track.w() * thumbFraction));
        thumbW = Math.min(thumbW, track.w());
        int thumbX = track.x() + Math.round((track.w() - thumbW) * position);
        return new Rect(thumbX, track.y(), thumbW, track.h());
    }

    public static void titleBar(UiGraphics g, Rect r, Component title, boolean active) {
        Theme theme = g.theme();
        int color = theme.color(ColorToken.TEXT_TITLE);
        if (useSkin(g, Skin.TITLE_BAR)) {
            g.sprite(skinSprite(g, Skin.TITLE_BAR), r);
        } else {
            color = surface(g, r, SurfaceKind.TITLE_BAR, active ? SurfaceState.SELECTED : SurfaceState.NONE).textOr(color);
        }
        String text = g.headerText(title, r.w() - 8);
        g.text(text, r.x() + 4, r.y() + (r.h() - 7) / 2, color, theme.textShadow());
    }

    public static void checkbox(UiGraphics g, Rect r, boolean checked, boolean hovered, boolean enabled) {
        checkbox(g, r, checked, hovered, enabled, checked ? 1f : 0f);
    }

    public static void checkbox(UiGraphics g, Rect r, boolean checked, boolean hovered, boolean enabled, float mark) {
        String key = checked ? Skin.CHECKBOX_CHECKED : Skin.CHECKBOX;
        if (useSkin(g, key)) {
            g.sprite(skinSprite(g, key), r);
            return;
        }
        int size = Math.min(r.w(), r.h());
        Rect box = r.align(size, size, Anchor.CENTER_LEFT);
        if (useSkin(g, Skin.INSET)) {
            inset(g, box);
            if (hovered && enabled) g.fill(box.inset(1), g.theme().color(ColorToken.HOVER));
        } else {
            surface(g, box, SurfaceKind.CHECKBOX, SurfaceState.of(enabled, hovered && enabled, false, checked, false));
        }
        if (mark > 0.01f) {
            Rect full = box.inset(2);
            int shrink = Math.round((1f - Mth.clamp(mark, 0f, 1f)) * (full.w() / 2f));
            surface(g, full.inset(shrink), SurfaceKind.CHECKBOX_MARK, SurfaceState.of(enabled, false, false, true, false));
        }
    }

    public static void radio(UiGraphics g, Rect r, boolean checked, boolean hovered, boolean enabled) {
        radio(g, r, checked, hovered, enabled, checked ? 1f : 0f);
    }

    public static void radio(UiGraphics g, Rect r, boolean checked, boolean hovered, boolean enabled, float mark) {
        int size = Math.min(r.w(), r.h());
        Rect box = r.align(size, size, Anchor.CENTER_LEFT);
        surface(g, box, SurfaceKind.RADIO, SurfaceState.of(enabled, hovered && enabled, false, checked, false));
        if (mark > 0.01f) {
            Rect full = box.inset(Math.max(2, size / 4));
            int shrink = Math.round((1f - Mth.clamp(mark, 0f, 1f)) * (full.w() / 2f));
            surface(g, full.inset(shrink), SurfaceKind.RADIO_MARK, SurfaceState.of(enabled, false, false, true, false));
        }
    }

    public static void switchControl(UiGraphics g, Rect r, float on, boolean hovered, boolean enabled, boolean focused) {
        boolean isOn = on >= 0.5f;
        int flags = SurfaceState.of(enabled, hovered && enabled, false, isOn, focused);
        Theme theme = g.theme();
        SurfaceStyle.Resolved offTrack = theme.resolved(SurfaceKind.SWITCH_TRACK, flags & ~SurfaceState.SELECTED);
        SurfaceStyle.Resolved onTrack = theme.resolved(SurfaceKind.SWITCH_TRACK, flags | SurfaceState.SELECTED);
        draw(g, r, blend(offTrack, onTrack, on));
        int pad = Math.max(2, r.h() / 6);
        int knob = Math.max(2, r.h() - pad * 2);
        int travel = Math.max(0, r.w() - pad * 2 - knob);
        int x = r.x() + pad + Math.round(travel * Mth.clamp(on, 0f, 1f));
        Rect thumb = new Rect(x, r.y() + pad, knob, knob);
        SurfaceStyle.Resolved offThumb = theme.resolved(SurfaceKind.SWITCH_THUMB, flags & ~SurfaceState.SELECTED);
        SurfaceStyle.Resolved onThumb = theme.resolved(SurfaceKind.SWITCH_THUMB, flags | SurfaceState.SELECTED);
        draw(g, thumb, blend(offThumb, onThumb, on));
    }

    public static void textField(UiGraphics g, Rect r, boolean focused, boolean enabled) {
        String key = focused ? Skin.TEXT_FIELD_FOCUSED : Skin.TEXT_FIELD;
        if (useSkin(g, key)) {
            g.sprite(skinSprite(g, key), r);
            return;
        }
        surface(g, r, SurfaceKind.FIELD, focused ? SurfaceState.FOCUSED : enabled ? SurfaceState.NONE : SurfaceState.DISABLED);
    }

    public static void progress(UiGraphics g, Rect r, float fraction, Axis axis, boolean reverse) {
        progress(g, r, fraction, axis, reverse, 0);
    }

    public static void progress(UiGraphics g, Rect r, float fraction, Axis axis, boolean reverse, int fillOverride) {
        Theme theme = g.theme();
        fraction = Mth.clamp(fraction, 0f, 1f);
        if (useSkin(g, Skin.PROGRESS_BG)) {
            g.sprite(skinSprite(g, Skin.PROGRESS_BG), r);
        } else if (useSkin(g, Skin.INSET)) {
            inset(g, r);
        } else {
            surface(g, r, SurfaceKind.PROGRESS_TRACK);
        }
        Rect inner = r.inset(1);
        if (inner.isEmpty()) return;
        Rect fill;
        Rect edge;
        if (axis == Axis.HORIZONTAL) {
            int w = Math.round(inner.w() * fraction);
            if (w <= 0) return;
            fill = reverse ? inner.rightPart(w) : inner.leftPart(w);
            edge = reverse ? fill.leftPart(1) : fill.rightPart(1);
        } else {
            int h = Math.round(inner.h() * fraction);
            if (h <= 0) return;
            fill = reverse ? inner.topPart(h) : inner.bottomPart(h);
            edge = reverse ? fill.bottomPart(1) : fill.topPart(1);
        }
        if (useSkin(g, Skin.PROGRESS_FILL)) {
            g.sprite(skinSprite(g, Skin.PROGRESS_FILL), fill);
            return;
        }
        SurfaceStyle.Resolved style = theme.resolved(SurfaceKind.PROGRESS_FILL, SurfaceState.NONE);
        Corners corners = style.mode() == CornerMode.SQUARE ? Corners.NONE
                : theme.resolved(SurfaceKind.PROGRESS_TRACK, SurfaceState.NONE).corners().shrink(1);
        Paint paint = fillOverride != 0 ? Paint.solid(fillOverride) : style.fill();
        if (paint != null) Shapes.fill(g, fill, corners, style.mode(), paint);
        if (style.glint()) Shapes.glint(g, fill, corners, style.mode(), theme.color(ColorToken.GLINT), Util.getMillis());
        if (corners.isSquare()) {
            g.fill(edge, theme.color(ColorToken.PROGRESS_EDGE));
        } else if (Colors.alpha(style.highlight()) > 0) {
            Shapes.edgeLine(g, fill, corners, style.mode(), true, style.highlight());
        }
    }

    public static void statBar(UiGraphics g, Rect r, float fraction, int fillColor) {
        Theme theme = g.theme();
        SurfaceStyle.Resolved track = surface(g, r, SurfaceKind.STAT_TRACK);
        Rect inner = r.inset(1);
        int w = Math.round(inner.w() * Mth.clamp(fraction, 0f, 1f));
        if (w > 0) {
            Shapes.fill(g, inner.leftPart(w), track.corners().shrink(1), track.mode(), Paint.solid(fillColor));
        }
    }

    public static void scrim(UiGraphics g, Rect r) {
        g.fill(r, g.theme().color(ColorToken.OVERLAY_DIM));
    }

    public static void focusRing(UiGraphics g, Rect r) {
        surface(g, r, SurfaceKind.FOCUS_RING);
    }

    public static void hoverTint(UiGraphics g, Rect r) {
        surface(g, r, SurfaceKind.HOVER_TINT);
    }

    public static void selectionTint(UiGraphics g, Rect r) {
        surface(g, r, SurfaceKind.SELECTION_TINT);
    }

    public static void resizeGrip(UiGraphics g, Rect r) {
        int color = g.theme().color(ColorToken.RESIZE_GRIP);
        int size = Math.min(r.w(), r.h());
        for (int i = 1; i < size; i += 2) {
            for (int k = 0; k <= i; k++) {
                int px = r.right() - 1 - i + k;
                int py = r.bottom() - 1 - k;
                g.fill(px, py, px + 1, py + 1, color);
            }
        }
    }

    public static void cornerAccents(UiGraphics g, Rect r, int length, int thickness, int color) {
        g.fill(r.x(), r.y(), r.x() + length, r.y() + thickness, color);
        g.fill(r.x(), r.y(), r.x() + thickness, r.y() + length, color);
        g.fill(r.right() - length, r.y(), r.right(), r.y() + thickness, color);
        g.fill(r.right() - thickness, r.y(), r.right(), r.y() + length, color);
        g.fill(r.x(), r.bottom() - thickness, r.x() + length, r.bottom(), color);
        g.fill(r.x(), r.bottom() - length, r.x() + thickness, r.bottom(), color);
        g.fill(r.right() - length, r.bottom() - thickness, r.right(), r.bottom(), color);
        g.fill(r.right() - thickness, r.bottom() - length, r.right(), r.bottom(), color);
    }

    public static void label(UiGraphics g, Rect r, Component text, int color, Align horizontal, Align vertical) {
        g.textIn(text, r, color, horizontal, vertical);
    }

    public static void separator(UiGraphics g, Rect r, Axis axis) {
        int color = g.theme().color(ColorToken.BORDER_SOFT);
        if (axis == Axis.HORIZONTAL) {
            g.fill(r.x(), r.centerY(), r.right(), r.centerY() + 1, color);
        } else {
            g.fill(r.centerX(), r.y(), r.centerX() + 1, r.bottom(), color);
        }
    }

    public static void vanillaChest(UiGraphics g, ResourceLocation texture, int x, int y, int rows) {
        int topH = rows * 18 + 17;
        g.blit(texture, x, y, 0, 0, 176, topH, 256, 256);
        g.blit(texture, x, y + topH, 0, 126, 176, 96, 256, 256);
    }
}
