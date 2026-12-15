package com.breakinblocks.bblib.ui.render;

import java.util.Locale;

public record Corners(int topLeft, int topRight, int bottomRight, int bottomLeft) {
    public static final Corners NONE = new Corners(0, 0, 0, 0);

    public static final int TOP_LEFT = 1;
    public static final int TOP_RIGHT = 2;
    public static final int BOTTOM_RIGHT = 4;
    public static final int BOTTOM_LEFT = 8;
    public static final int ALL = 15;
    public static final int TOP = TOP_LEFT | TOP_RIGHT;
    public static final int BOTTOM = BOTTOM_LEFT | BOTTOM_RIGHT;
    public static final int LEFT = TOP_LEFT | BOTTOM_LEFT;
    public static final int RIGHT = TOP_RIGHT | BOTTOM_RIGHT;

    public static Corners all(int radius) {
        return radius <= 0 ? NONE : new Corners(radius, radius, radius, radius);
    }

    public static Corners of(int radius, int mask) {
        if (radius <= 0 || mask == 0) return NONE;
        return new Corners((mask & TOP_LEFT) != 0 ? radius : 0, (mask & TOP_RIGHT) != 0 ? radius : 0,
                (mask & BOTTOM_RIGHT) != 0 ? radius : 0, (mask & BOTTOM_LEFT) != 0 ? radius : 0);
    }

    public static int parseMask(String text) {
        if (text == null) return ALL;
        int mask = 0;
        for (String part : text.toLowerCase(Locale.ROOT).split("[,\\s|+]+")) {
            mask |= switch (part) {
                case "all", "" -> ALL;
                case "top" -> TOP;
                case "bottom" -> BOTTOM;
                case "left" -> LEFT;
                case "right" -> RIGHT;
                case "top_left" -> TOP_LEFT;
                case "top_right" -> TOP_RIGHT;
                case "bottom_left" -> BOTTOM_LEFT;
                case "bottom_right" -> BOTTOM_RIGHT;
                case "none" -> 0;
                default -> 0;
            };
        }
        return mask;
    }

    public static String maskName(int mask) {
        return switch (mask) {
            case ALL -> "all";
            case TOP -> "top";
            case BOTTOM -> "bottom";
            case LEFT -> "left";
            case RIGHT -> "right";
            case 0 -> "none";
            default -> {
                StringBuilder builder = new StringBuilder();
                if ((mask & TOP_LEFT) != 0) builder.append("top_left,");
                if ((mask & TOP_RIGHT) != 0) builder.append("top_right,");
                if ((mask & BOTTOM_RIGHT) != 0) builder.append("bottom_right,");
                if ((mask & BOTTOM_LEFT) != 0) builder.append("bottom_left,");
                yield builder.substring(0, builder.length() - 1);
            }
        };
    }

    public boolean isSquare() {
        return topLeft <= 0 && topRight <= 0 && bottomRight <= 0 && bottomLeft <= 0;
    }

    public int max() {
        return Math.max(Math.max(topLeft, topRight), Math.max(bottomRight, bottomLeft));
    }

    public Corners clamp(int w, int h) {
        int limit = Math.max(0, Math.min(w, h) / 2);
        if (max() <= limit) return this;
        return new Corners(Math.min(topLeft, limit), Math.min(topRight, limit), Math.min(bottomRight, limit), Math.min(bottomLeft, limit));
    }

    public Corners shrink(int amount) {
        if (amount == 0) return this;
        return new Corners(shrinkOne(topLeft, amount), shrinkOne(topRight, amount), shrinkOne(bottomRight, amount), shrinkOne(bottomLeft, amount));
    }

    private static int shrinkOne(int radius, int amount) {
        if (radius <= 0) return 0;
        return Math.max(0, radius - amount);
    }

    public Corners scale(int factor) {
        if (factor == 1) return this;
        return new Corners(topLeft * factor, topRight * factor, bottomRight * factor, bottomLeft * factor);
    }
}
