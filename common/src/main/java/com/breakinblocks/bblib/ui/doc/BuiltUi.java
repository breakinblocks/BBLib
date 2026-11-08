package com.breakinblocks.bblib.ui.doc;

import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class BuiltUi {
    private final UiDocument document;
    private Widget root;
    private final Map<String, Widget> byId = new LinkedHashMap<>();
    private final Map<UiNode, Widget> widgetsByNode = new IdentityHashMap<>();
    private final Map<Widget, UiNode> nodesByWidget = new IdentityHashMap<>();

    BuiltUi(UiDocument document) {
        this.document = document;
    }

    void record(UiNode node, Widget widget) {
        widgetsByNode.put(node, widget);
        nodesByWidget.put(widget, node);
        if (node.id() != null) byId.putIfAbsent(node.id(), widget);
    }

    void root(Widget root) {
        this.root = root;
    }

    public UiDocument document() {
        return document;
    }

    public Widget root() {
        return root;
    }

    @Nullable
    public Widget find(String id) {
        return byId.get(id);
    }

    public <W extends Widget> W get(String id, Class<W> type) {
        Widget widget = byId.get(id);
        if (widget == null) throw new IllegalArgumentException("No widget with id '" + id + "' in layout " + document.name());
        if (!type.isInstance(widget)) {
            throw new IllegalArgumentException("Widget '" + id + "' is a " + widget.getClass().getSimpleName() + ", not a " + type.getSimpleName());
        }
        return type.cast(widget);
    }

    public Map<String, Widget> byId() {
        return Collections.unmodifiableMap(byId);
    }

    @Nullable
    public Widget widgetOf(UiNode node) {
        return widgetsByNode.get(node);
    }

    @Nullable
    public Panel contentOf(UiNode node) {
        Widget widget = widgetsByNode.get(node);
        if (widget == null) return null;
        WidgetType<?> type = WidgetTypes.get(node.type());
        if (type != null) return type.content(widget);
        return widget instanceof Panel panel ? panel : null;
    }

    @Nullable
    public UiNode nodeOf(Widget widget) {
        return nodesByWidget.get(widget);
    }
}
