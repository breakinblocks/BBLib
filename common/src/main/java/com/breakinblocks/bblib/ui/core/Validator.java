package com.breakinblocks.bblib.ui.core;

import com.breakinblocks.bblib.BBLib;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

@FunctionalInterface
public interface Validator<T> {
    @Nullable
    Component validate(T value);

    default boolean test(T value) {
        return check(this, value) == null;
    }

    default Validator<T> and(Validator<? super T> other) {
        return value -> {
            Component error = validate(value);
            return error != null ? error : other.validate(value);
        };
    }

    static <T> Validator<T> of(Predicate<? super T> test) {
        return value -> test.test(value) ? null : Component.empty();
    }

    static <T> Validator<T> of(Predicate<? super T> test, Component message) {
        return value -> test.test(value) ? null : message;
    }

    static <T> Validator<T> of(Predicate<? super T> test, Supplier<Component> message) {
        return value -> {
            if (test.test(value)) return null;
            Component resolved = message.get();
            return resolved == null ? Component.empty() : resolved;
        };
    }

    @Nullable
    static <T> Component check(@Nullable Validator<? super T> validator, T value) {
        if (validator == null) return null;
        try {
            return validator.validate(value);
        } catch (RuntimeException e) {
            BBLib.LOGGER.debug("Validator threw for value {}", value, e);
            return Component.empty();
        }
    }

    static boolean hasMessage(@Nullable Component error) {
        return error != null && !error.getString().isEmpty();
    }

    static List<Component> withError(@Nullable List<Component> lines, @Nullable Component error) {
        List<Component> base = lines == null ? List.of() : lines;
        if (!hasMessage(error)) return base;
        List<Component> out = new ArrayList<>(base.size() + 1);
        out.add(error.copy().withStyle(style -> style.getColor() == null ? style.withColor(ChatFormatting.RED) : style));
        out.addAll(base);
        return out;
    }
}
