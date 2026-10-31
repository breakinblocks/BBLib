package com.breakinblocks.bblib.ui.doc;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Anchor;
import com.breakinblocks.bblib.ui.geom.Insets;
import com.breakinblocks.bblib.ui.widget.Label;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public final class UiBuilder {
    private final UiDocument document;
    private final Map<String, Function<UiNode, ? extends Widget>> overrides = new HashMap<>();

    public UiBuilder(UiDocument document) {
        this.document = document;
    }

    public UiBuilder override(String id, Function<UiNode, ? extends Widget> factory) {
        overrides.put(id, factory);
        return this;
    }

    public BuiltUi build() {
        BuiltUi out = new BuiltUi(document);
        out.root(build(document.root(), out));
        return out;
    }

    private Widget build(UiNode node, BuiltUi out) {
        WidgetType<?> type = WidgetTypes.get(node.type());
        Function<UiNode, ? extends Widget> override = node.id() == null ? null : overrides.get(node.id());
        Widget widget;
        if (override != null) {
            widget = override.apply(node);
        } else if (type != null) {
            widget = type.create(node);
        } else {
            widget = new Label(Component.literal("Unknown widget type: " + node.type())).colorToken(ColorToken.NEGATIVE);
        }
        applyCommon(widget, node);
        out.record(node, widget);
        if (widget instanceof Panel) {
            for (UiNode child : node.children()) {
                Widget built = build(child, out);
                if (type != null) {
                    type.addChild(widget, built, child, layoutData(child));
                } else {
                    ((Panel) widget).add(built, layoutData(child));
                }
            }
        }
        return widget;
    }

    public static void applyCommon(Widget widget, UiNode node) {
        if (node.id() != null) widget.id(node.id());
        Map<String, Object> props = node.props();
        if (props.containsKey("x") || props.containsKey("y")) {
            widget.setPos(PropertySpec.asInt(props.get("x")), PropertySpec.asInt(props.get("y")));
        }
        if (props.containsKey("w") || props.containsKey("h")) {
            int w = props.containsKey("w") ? PropertySpec.asInt(props.get("w")) : widget.width();
            int h = props.containsKey("h") ? PropertySpec.asInt(props.get("h")) : widget.height();
            widget.setSize(w, h);
        }
        if (props.containsKey("visible")) widget.setVisible(PropertySpec.asBool(props.get("visible")));
        if (props.containsKey("enabled")) widget.setEnabled(PropertySpec.asBool(props.get("enabled")));
        if (props.containsKey("tooltip") && !PropertySpec.asString(props.get("tooltip")).isEmpty()) {
            widget.tooltip(PropertySpec.asText(props.get("tooltip")));
        }
    }

    public static LayoutData layoutData(UiNode node) {
        Map<String, Object> l = node.layout();
        LayoutData data = l.containsKey("anchor") ? LayoutData.anchored(anchor(l.get("anchor"))) : LayoutData.create();
        if (l.containsKey("offsetX") || l.containsKey("offsetY")) {
            data.offset(PropertySpec.asInt(l.get("offsetX")), PropertySpec.asInt(l.get("offsetY")));
        }
        if (l.containsKey("weight") && PropertySpec.asDouble(l.get("weight")) > 0) data.weight((float) PropertySpec.asDouble(l.get("weight")));
        if (PropertySpec.asBool(l.get("fill"))) data.fill(true);
        if (l.containsKey("width") && PropertySpec.asInt(l.get("width")) >= 0) data.width(PropertySpec.asInt(l.get("width")));
        if (l.containsKey("height") && PropertySpec.asInt(l.get("height")) >= 0) data.height(PropertySpec.asInt(l.get("height")));
        if (l.containsKey("margin") && !PropertySpec.asString(l.get("margin")).isBlank()) data.margin(insets(l.get("margin")));
        if (l.containsKey("crossAlign")) data.crossAlign(WidgetTypes.align(l.get("crossAlign")));
        if (l.containsKey("column") || l.containsKey("row")) {
            data.at(PropertySpec.asInt(l.getOrDefault("column", 0)), PropertySpec.asInt(l.getOrDefault("row", 0)));
        }
        if (l.containsKey("columnSpan") || l.containsKey("rowSpan")) {
            data.span(Math.max(1, PropertySpec.asInt(l.getOrDefault("columnSpan", 1))), Math.max(1, PropertySpec.asInt(l.getOrDefault("rowSpan", 1))));
        }
        if (PropertySpec.asBool(l.get("lineBreak"))) data.lineBreak(true);
        return data;
    }

    public static Anchor anchor(Object value) {
        try {
            return Anchor.valueOf(PropertySpec.asString(value).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Anchor.TOP_LEFT;
        }
    }

    public static Insets insets(Object value) {
        String[] parts = PropertySpec.asString(value).split(",");
        int[] v = new int[4];
        for (int i = 0; i < parts.length && i < 4; i++) {
            v[i] = PropertySpec.asInt(parts[i].strip());
        }
        if (parts.length == 1) return Insets.all(v[0]);
        if (parts.length == 2) return Insets.symmetric(v[0], v[1]);
        return new Insets(v[0], v[1], v[2], v[3]);
    }
}
