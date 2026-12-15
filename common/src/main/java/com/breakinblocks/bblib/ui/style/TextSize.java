package com.breakinblocks.bblib.ui.style;

import java.util.Locale;

public enum TextSize {
    XS(0.5f),
    SM(0.75f),
    MD(1f),
    LG(1.5f),
    XL(2f);

    private final float scale;

    TextSize(float scale) {
        this.scale = scale;
    }

    public float scale() {
        return scale;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static TextSize parse(String text, TextSize fallback) {
        if (text == null) return fallback;
        for (TextSize size : values()) {
            if (size.id().equalsIgnoreCase(text.strip())) return size;
        }
        return fallback;
    }

    public static TextSize nearest(float scale) {
        TextSize best = MD;
        for (TextSize size : values()) {
            if (Math.abs(size.scale - scale) < Math.abs(best.scale - scale)) best = size;
        }
        return best;
    }
}
