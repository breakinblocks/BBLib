package com.breakinblocks.bblib.ui.style;

import java.util.Locale;

public enum CornerMode {
    SQUARE,
    CHAMFER,
    PIXEL,
    SMOOTH;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static CornerMode parse(String text, CornerMode fallback) {
        if (text == null) return fallback;
        return switch (text.strip().toLowerCase(Locale.ROOT)) {
            case "square", "none" -> SQUARE;
            case "chamfer", "notch" -> CHAMFER;
            case "pixel", "round", "rounded" -> PIXEL;
            case "smooth", "hd", "aa" -> SMOOTH;
            default -> fallback;
        };
    }
}
