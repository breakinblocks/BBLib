package com.breakinblocks.bblib.ui.style;

import com.breakinblocks.bblib.ui.color.Theme;

import java.util.Locale;

public enum ControlSize {
    SM(12, 3),
    MD(-1, 4),
    LG(20, 8),
    ICON(-1, 0);

    private final int height;
    private final int padding;

    ControlSize(int height, int padding) {
        this.height = height;
        this.padding = padding;
    }

    public int height(Theme theme) {
        return height > 0 ? height : theme.buttonHeight();
    }

    public int height() {
        return height > 0 ? height : 14;
    }

    public int padding() {
        return padding;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ControlSize parse(String text, ControlSize fallback) {
        if (text == null) return fallback;
        for (ControlSize size : values()) {
            if (size.id().equalsIgnoreCase(text.strip())) return size;
        }
        return fallback;
    }
}
