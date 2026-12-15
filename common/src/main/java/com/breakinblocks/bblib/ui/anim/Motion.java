package com.breakinblocks.bblib.ui.anim;

import com.breakinblocks.bblib.ui.color.Theme;

public final class Motion {
    private static volatile boolean reduced;
    private static volatile float speed = 1f;

    private Motion() {
    }

    public static boolean reduced() {
        return reduced;
    }

    public static void setReduced(boolean value) {
        reduced = value;
    }

    public static float speed() {
        return speed;
    }

    public static void setSpeed(float value) {
        speed = Math.max(0.05f, value);
    }

    public static long duration(Theme theme) {
        return duration(theme, 1f);
    }

    public static long duration(Theme theme, float factor) {
        if (reduced) return 0;
        int base = theme.motion();
        if (base <= 0) return 0;
        return Math.round(base * factor / speed);
    }

    public static float follow(AnimatedFloat value, float target, Theme theme) {
        return follow(value, target, theme, 1f);
    }

    public static float follow(AnimatedFloat value, float target, Theme theme, float factor) {
        if (Float.isNaN(value.target())) {
            value.set(target);
            return target;
        }
        if (value.target() != target) {
            long duration = duration(theme, factor);
            if (duration <= 0) {
                value.set(target);
            } else {
                value.animateTo(target, duration);
            }
        }
        return value.get();
    }
}
