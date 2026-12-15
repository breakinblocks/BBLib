package com.breakinblocks.bblib.ui.color;

import org.jetbrains.annotations.Nullable;

final class DerivedTokens {
    private DerivedTokens() {
    }

    @Nullable
    static Integer derive(Theme t, ColorToken token) {
        return switch (token.name()) {
            case "background" -> t.color(ColorToken.WINDOW_BG);
            case "foreground", "card_fg", "popover_fg", "secondary_fg" -> t.color(ColorToken.TEXT);
            case "card", "popover" -> t.color(ColorToken.PANEL_BG);
            case "primary", "info", "link" -> t.color(ColorToken.ACCENT);
            case "primary_fg" -> Colors.contrastText(t.color(ColorToken.PRIMARY));
            case "secondary" -> t.color(ColorToken.BUTTON_BG);
            case "muted" -> t.color(ColorToken.INSET_BG);
            case "muted_fg" -> t.color(ColorToken.TEXT_DIM);
            case "destructive" -> t.color(ColorToken.NEGATIVE);
            case "destructive_fg" -> Colors.contrastText(t.color(ColorToken.DESTRUCTIVE));
            case "border", "input" -> t.color(ColorToken.BORDER_SOFT);
            case "ring" -> t.color(ColorToken.FOCUS);
            case "shadow" -> luminanceOf(t, ColorToken.WINDOW_BG) < 128 ? 0xC0000000 : 0x50000000;
            case "highlight" -> luminanceOf(t, ColorToken.WINDOW_BG) < 128 ? 0x1CFFFFFF : 0x90FFFFFF;
            case "glint" -> 0xA0B070FF;
            case "skeleton" -> Colors.lighten(t.color(ColorToken.INSET_BG), 0.08f);
            case "positive" -> 0xFF58E07E;
            case "warning" -> 0xFFE0B458;
            case "negative" -> 0xFFE05858;
            default -> null;
        };
    }

    private static int luminanceOf(Theme t, ColorToken token) {
        return Colors.luminance(t.color(token));
    }
}
