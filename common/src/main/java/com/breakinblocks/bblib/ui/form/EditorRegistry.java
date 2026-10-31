package com.breakinblocks.bblib.ui.form;

import com.breakinblocks.bblib.ui.core.Widget;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

public final class EditorRegistry<T> {
    private record Rule<T>(Predicate<T> test, Function<T, ? extends Widget> factory) {
    }

    private final Map<Class<?>, Function<Object, ? extends Widget>> byClass = new LinkedHashMap<>();
    private final List<Rule<T>> rules = new ArrayList<>();
    @Nullable
    private Function<T, ? extends Widget> fallback;

    @SuppressWarnings("unchecked")
    public <S extends T> EditorRegistry<T> register(Class<S> type, Function<S, ? extends Widget> factory) {
        byClass.put(type, value -> factory.apply((S) value));
        return this;
    }

    public EditorRegistry<T> when(Predicate<T> test, Function<T, ? extends Widget> factory) {
        rules.add(new Rule<>(test, factory));
        return this;
    }

    public EditorRegistry<T> fallback(@Nullable Function<T, ? extends Widget> factory) {
        this.fallback = factory;
        return this;
    }

    public boolean supports(@Nullable T value) {
        return value != null && (matchingRule(value) != null || factoryFor(value.getClass()) != null || fallback != null);
    }

    @Nullable
    public Widget create(@Nullable T value) {
        if (value == null) return null;
        Rule<T> rule = matchingRule(value);
        if (rule != null) return rule.factory().apply(value);
        Function<Object, ? extends Widget> factory = factoryFor(value.getClass());
        if (factory != null) return factory.apply(value);
        return fallback == null ? null : fallback.apply(value);
    }

    @Nullable
    private Rule<T> matchingRule(T value) {
        for (Rule<T> rule : rules) {
            if (rule.test().test(value)) return rule;
        }
        return null;
    }

    @Nullable
    private Function<Object, ? extends Widget> factoryFor(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            Function<Object, ? extends Widget> factory = byClass.get(c);
            if (factory != null) return factory;
        }
        Deque<Class<?>> queue = new ArrayDeque<>();
        Set<Class<?>> seen = new HashSet<>();
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Class<?> i : c.getInterfaces()) queue.add(i);
        }
        while (!queue.isEmpty()) {
            Class<?> next = queue.poll();
            if (!seen.add(next)) continue;
            Function<Object, ? extends Widget> factory = byClass.get(next);
            if (factory != null) return factory;
            for (Class<?> i : next.getInterfaces()) queue.add(i);
        }
        return null;
    }
}
