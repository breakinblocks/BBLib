package com.breakinblocks.bblib.ui.style;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.color.Colors;
import com.breakinblocks.bblib.ui.color.Theme;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ColorRef {
    private static final Map<String, Parsed> CACHE = new ConcurrentHashMap<>();

    private record Parsed(@Nullable ColorToken token, int literal, char op, float amount) {
        int apply(Theme theme) {
            int base = token != null ? theme.color(token) : literal;
            return switch (op) {
                case '/' -> Colors.multiplyAlpha(base, amount);
                case '+' -> Colors.lighten(base, amount);
                case '-' -> Colors.darken(base, amount);
                case '*' -> Colors.multiply(base, amount);
                default -> base;
            };
        }
    }

    private static final Parsed NONE = new Parsed(null, 0, ' ', 0f);

    private ColorRef() {
    }

    public static boolean isNone(@Nullable String ref) {
        return ref == null || ref.isBlank() || parse(ref) == NONE;
    }

    public static int resolve(Theme theme, @Nullable String ref, int fallback) {
        if (ref == null || ref.isBlank()) return fallback;
        return parse(ref).apply(theme);
    }

    public static int resolve(Theme theme, @Nullable String ref) {
        return resolve(theme, ref, 0);
    }

    private static Parsed parse(String ref) {
        return CACHE.computeIfAbsent(ref, ColorRef::doParse);
    }

    private static Parsed doParse(String raw) {
        String text = raw.strip().toLowerCase(Locale.ROOT);
        if (text.equals("none") || text.equals("transparent")) return NONE;
        char op = ' ';
        float amount = 0f;
        int index = -1;
        for (int i = text.length() - 1; i > 0; i--) {
            char c = text.charAt(i);
            if (c == '/' || c == '+' || c == '*' || (c == '-' && i > 0)) {
                String number = text.substring(i + 1);
                if (!number.isEmpty() && number.chars().allMatch(ch -> Character.isDigit(ch) || ch == '.')) {
                    index = i;
                    op = c;
                    try {
                        amount = Float.parseFloat(number) / 100f;
                    } catch (NumberFormatException e) {
                        index = -1;
                    }
                }
                break;
            }
            if (!Character.isDigit(c) && c != '.') break;
        }
        String base = index >= 0 ? text.substring(0, index) : text;
        if (base.startsWith("#") || base.startsWith("0x")) {
            return new Parsed(null, Colors.parse(base, 0xFFFF00FF), op, amount);
        }
        return new Parsed(ColorToken.of(base), 0, op, amount);
    }

    public static String token(ColorToken token) {
        return token.name();
    }

    public static String literal(int color) {
        return Colors.toHex(color);
    }
}
