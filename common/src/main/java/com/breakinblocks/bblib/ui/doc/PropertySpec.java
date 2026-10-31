package com.breakinblocks.bblib.ui.doc;

import com.breakinblocks.bblib.ui.core.Widget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

public record PropertySpec<W extends Widget>(String name, Kind kind, @Nullable Object defaultValue, List<String> options,
                                             BiConsumer<W, Object> applier) {
    public enum Kind {
        STRING,
        TEXT,
        INT,
        DECIMAL,
        BOOL,
        CHOICE,
        LIST,
        COLOR,
        ID
    }

    public static <W extends Widget> PropertySpec<W> of(String name, Kind kind, @Nullable Object defaultValue, BiConsumer<W, Object> applier) {
        return new PropertySpec<>(name, kind, defaultValue, List.of(), applier);
    }

    public static <W extends Widget> PropertySpec<W> info(String name, Kind kind, @Nullable Object defaultValue) {
        return new PropertySpec<>(name, kind, defaultValue, List.of(), (w, v) -> {
        });
    }

    public static <W extends Widget> PropertySpec<W> choice(String name, List<String> options, String defaultValue, BiConsumer<W, Object> applier) {
        return new PropertySpec<>(name, Kind.CHOICE, defaultValue, List.copyOf(options), applier);
    }

    @SuppressWarnings("unchecked")
    public void apply(Widget widget, Object value) {
        applier.accept((W) widget, value);
    }

    public static String asString(@Nullable Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    public static Component asText(@Nullable Object value) {
        String text = asString(value);
        return text.startsWith("$") ? Component.translatable(text.substring(1)) : Component.literal(text);
    }

    public static int asInt(@Nullable Object value) {
        if (value instanceof Number n) return n.intValue();
        try {
            return (int) Math.round(Double.parseDouble(asString(value)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static double asDouble(@Nullable Object value) {
        if (value instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(asString(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static boolean asBool(@Nullable Object value) {
        if (value instanceof Boolean b) return b;
        return Boolean.parseBoolean(asString(value));
    }

    public static List<String> asList(@Nullable Object value) {
        if (value instanceof List<?> list) {
            List<String> out = new ArrayList<>(list.size());
            for (Object item : list) out.add(String.valueOf(item));
            return out;
        }
        String text = asString(value);
        List<String> out = new ArrayList<>();
        for (String part : text.split(",")) {
            if (!part.isBlank()) out.add(part.strip());
        }
        return out;
    }

    public static int asColor(@Nullable Object value) {
        if (value instanceof Number n) return n.intValue();
        String text = asString(value).strip();
        if (text.startsWith("#")) text = text.substring(1);
        if (text.startsWith("0x") || text.startsWith("0X")) text = text.substring(2);
        try {
            long parsed = Long.parseLong(text, 16);
            return text.length() <= 6 ? (int) (0xFF000000L | parsed) : (int) parsed;
        } catch (NumberFormatException e) {
            return 0xFFFFFFFF;
        }
    }

    @Nullable
    public static ResourceLocation asId(@Nullable Object value) {
        String text = asString(value).strip();
        return text.isEmpty() ? null : ResourceLocation.tryParse(text);
    }
}
