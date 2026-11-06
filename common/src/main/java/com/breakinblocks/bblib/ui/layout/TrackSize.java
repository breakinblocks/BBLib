package com.breakinblocks.bblib.ui.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record TrackSize(Kind kind, float value) {
    public enum Kind {
        AUTO, FIXED, STAR
    }

    public static final TrackSize AUTO = new TrackSize(Kind.AUTO, 0);

    public static TrackSize fixed(int size) {
        return new TrackSize(Kind.FIXED, Math.max(0, size));
    }

    public static TrackSize star(float weight) {
        return new TrackSize(Kind.STAR, weight);
    }

    public static TrackSize parse(String text) {
        String clean = text.strip().toLowerCase(Locale.ROOT);
        try {
            if (clean.endsWith("*")) {
                String weight = clean.substring(0, clean.length() - 1).strip();
                float value = weight.isEmpty() ? 1 : Float.parseFloat(weight);
                return value > 0 ? star(value) : AUTO;
            }
            if (clean.isEmpty() || clean.equals("auto")) return AUTO;
            int value = Integer.parseInt(clean);
            return value >= 0 ? fixed(value) : AUTO;
        } catch (NumberFormatException e) {
            return AUTO;
        }
    }

    public static List<TrackSize> parseList(String text) {
        List<TrackSize> sizes = new ArrayList<>();
        if (text.isBlank()) return sizes;
        for (String part : text.split(",")) sizes.add(parse(part));
        return sizes;
    }
}
