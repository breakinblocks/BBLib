package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;

public class SwitchPanel<T> extends Panel {
    private final Supplier<T> source;
    private final Function<T, ? extends Widget> builder;
    private BiPredicate<T, T> same = (a, b) -> a == b;
    @Nullable
    private Component emptyText;
    private boolean built;
    @Nullable
    private T shown;
    @Nullable
    private Widget content;

    public SwitchPanel(Supplier<T> source, Function<T, ? extends Widget> builder) {
        this.source = source;
        this.builder = builder;
    }

    public SwitchPanel<T> emptyText(@Nullable Component text) {
        this.emptyText = text;
        if (built && (content == null || content instanceof EmptyLabel)) refresh();
        return this;
    }

    public SwitchPanel<T> sameWhen(BiPredicate<T, T> same) {
        this.same = same;
        return this;
    }

    @Nullable
    public T shown() {
        return shown;
    }

    @Nullable
    public Widget content() {
        return content instanceof EmptyLabel ? null : content;
    }

    public boolean sync() {
        T current = source.get();
        if (built && (current == null ? shown == null : shown != null && same.test(shown, current))) return false;
        rebuild(current);
        return true;
    }

    public void refresh() {
        rebuild(source.get());
    }

    private void rebuild(@Nullable T value) {
        clear();
        built = true;
        shown = value;
        Widget next = value == null ? null : builder.apply(value);
        if (next == null && emptyText != null) next = new EmptyLabel(emptyText);
        content = next;
        if (next != null) add(next, LayoutData.filled());
    }

    @Override
    protected void beforeRender(UiGraphics g) {
        sync();
        super.beforeRender(g);
    }

    private static final class EmptyLabel extends Label {
        private EmptyLabel(Component text) {
            super(text);
            dim();
        }
    }
}
