package com.breakinblocks.bblib.ui.doc;

import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public final class WidgetType<W extends Widget> {
    public interface ChildAdder<W extends Widget> {
        void add(W parent, Widget child, UiNode childNode, LayoutData data);
    }

    private final String name;
    private final String displayName;
    private final String category;
    private final Class<W> widgetClass;
    private final Function<UiNode, W> factory;
    private final List<PropertySpec<W>> properties;
    private final List<PropertySpec<Widget>> childLayout;
    @Nullable
    private final BiConsumer<W, UiNode> after;
    @Nullable
    private final ChildAdder<W> adder;
    @Nullable
    private final Function<W, Panel> content;
    private final boolean container;
    private final int defaultWidth;
    private final int defaultHeight;

    private WidgetType(Builder<W> builder) {
        this.name = builder.name;
        this.displayName = builder.displayName;
        this.category = builder.category;
        this.widgetClass = builder.widgetClass;
        this.factory = builder.factory;
        this.properties = List.copyOf(builder.properties);
        this.childLayout = List.copyOf(builder.childLayout);
        this.after = builder.after;
        this.adder = builder.adder;
        this.content = builder.content;
        this.container = builder.container;
        this.defaultWidth = builder.defaultWidth;
        this.defaultHeight = builder.defaultHeight;
    }

    public static <W extends Widget> Builder<W> builder(String name, Class<W> widgetClass, Function<UiNode, W> factory) {
        return new Builder<>(name, widgetClass, factory);
    }

    public String name() {
        return name;
    }

    public String displayName() {
        return displayName;
    }

    public String category() {
        return category;
    }

    public Class<W> widgetClass() {
        return widgetClass;
    }

    public boolean isContainer() {
        return container;
    }

    public int defaultWidth() {
        return defaultWidth;
    }

    public int defaultHeight() {
        return defaultHeight;
    }

    public List<PropertySpec<W>> properties() {
        return Collections.unmodifiableList(properties);
    }

    public List<PropertySpec<Widget>> childLayout() {
        return Collections.unmodifiableList(childLayout);
    }

    @Nullable
    public PropertySpec<W> property(String name) {
        for (PropertySpec<W> spec : properties) {
            if (spec.name().equals(name)) return spec;
        }
        return null;
    }

    public W create(UiNode node) {
        W widget = factory.apply(node);
        for (PropertySpec<W> spec : properties) {
            Object value = node.props().get(spec.name());
            if (value != null) spec.applier().accept(widget, value);
        }
        if (after != null) after.accept(widget, node);
        return widget;
    }

    @SuppressWarnings("unchecked")
    public void addChild(Widget parent, Widget child, UiNode childNode, LayoutData data) {
        if (adder != null) {
            adder.add((W) parent, child, childNode, data);
            return;
        }
        Panel panel = content(parent);
        if (panel != null) panel.add(child, data);
    }

    @Nullable
    public Panel content(Widget widget) {
        if (content != null && widgetClass.isInstance(widget)) return content.apply(widgetClass.cast(widget));
        return widget instanceof Panel panel ? panel : null;
    }

    public static final class Builder<W extends Widget> {
        private final String name;
        private final Class<W> widgetClass;
        private final Function<UiNode, W> factory;
        private String displayName;
        private String category = "Other";
        private final List<PropertySpec<W>> properties = new ArrayList<>();
        private final List<PropertySpec<Widget>> childLayout = new ArrayList<>();
        @Nullable
        private BiConsumer<W, UiNode> after;
        @Nullable
        private ChildAdder<W> adder;
        @Nullable
        private Function<W, Panel> content;
        private boolean container;
        private int defaultWidth = 60;
        private int defaultHeight = 14;

        private Builder(String name, Class<W> widgetClass, Function<UiNode, W> factory) {
            this.name = name;
            this.widgetClass = widgetClass;
            this.factory = factory;
            this.displayName = name;
        }

        public Builder<W> displayName(String displayName) {
            this.displayName = displayName;
            return this;
        }

        public Builder<W> category(String category) {
            this.category = category;
            return this;
        }

        public Builder<W> prop(PropertySpec<W> spec) {
            properties.add(spec);
            return this;
        }

        public Builder<W> props(List<PropertySpec<W>> specs) {
            properties.addAll(specs);
            return this;
        }

        public Builder<W> childLayout(PropertySpec<Widget> spec) {
            childLayout.add(spec);
            return this;
        }

        public Builder<W> after(BiConsumer<W, UiNode> after) {
            this.after = after;
            return this;
        }

        public Builder<W> container(ChildAdder<W> adder) {
            this.container = true;
            this.adder = adder;
            return this;
        }

        public Builder<W> container() {
            this.container = true;
            return this;
        }

        public Builder<W> content(Function<W, Panel> content) {
            this.container = true;
            this.content = content;
            return this;
        }

        public Builder<W> defaultSize(int width, int height) {
            this.defaultWidth = width;
            this.defaultHeight = height;
            return this;
        }

        public WidgetType<W> build() {
            return new WidgetType<>(this);
        }
    }
}
