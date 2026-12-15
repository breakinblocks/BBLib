package com.breakinblocks.bblib.ui.style;

import java.util.List;

public final class SurfaceState {
    public static final int NONE = 0;
    public static final int HOVER = 1;
    public static final int PRESSED = 2;
    public static final int FOCUSED = 4;
    public static final int DISABLED = 8;
    public static final int SELECTED = 16;
    public static final int COUNT = 32;

    public static final List<String> NAMES = List.of("hover", "focused", "selected", "pressed", "disabled");
    public static final int[] ORDER = {HOVER, FOCUSED, SELECTED, PRESSED, DISABLED};

    private SurfaceState() {
    }

    public static int of(boolean enabled, boolean hovered, boolean pressed, boolean selected, boolean focused) {
        int flags = 0;
        if (!enabled) flags |= DISABLED;
        if (hovered) flags |= HOVER;
        if (pressed) flags |= PRESSED;
        if (selected) flags |= SELECTED;
        if (focused) flags |= FOCUSED;
        return flags;
    }

    public static int flag(String name) {
        return switch (name) {
            case "hover", "hovered" -> HOVER;
            case "pressed", "active" -> PRESSED;
            case "focused", "focus" -> FOCUSED;
            case "disabled" -> DISABLED;
            case "selected", "checked", "on" -> SELECTED;
            default -> 0;
        };
    }

    public static String name(int flag) {
        return switch (flag) {
            case HOVER -> "hover";
            case PRESSED -> "pressed";
            case FOCUSED -> "focused";
            case DISABLED -> "disabled";
            case SELECTED -> "selected";
            default -> "";
        };
    }

    public static boolean has(int flags, int flag) {
        return (flags & flag) != 0;
    }
}
