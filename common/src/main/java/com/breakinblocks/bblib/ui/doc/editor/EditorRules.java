package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.ui.doc.PropertySpec;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetType;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class EditorRules {
    public static final String ROOT = "root";
    public static final String OTHER = "other";

    private static final Set<String> LINEAR = Set.of("vertical", "horizontal");

    private EditorRules() {
    }

    public static String layoutOf(UiNode container) {
        WidgetType<?> type = WidgetTypes.get(container.type());
        if (type == null) return OTHER;
        PropertySpec<?> layout = type.property("layout");
        if (layout != null) {
            Object value = container.props().get("layout");
            return PropertySpec.asString(value != null ? value : layout.defaultValue());
        }
        return switch (container.type()) {
            case "tabs", "form" -> container.type();
            default -> OTHER;
        };
    }

    public static String parentLayout(UiDocument doc, UiNode node) {
        if (node == doc.root()) return ROOT;
        UiNode parent = doc.root().parentOf(node);
        return parent == null ? OTHER : layoutOf(parent);
    }

    public static boolean isContainer(UiNode node) {
        WidgetType<?> type = WidgetTypes.get(node.type());
        return type != null && type.isContainer();
    }

    public static boolean canMove(UiDocument doc, UiNode node) {
        String layout = parentLayout(doc, node);
        return layout.equals(ROOT) || layout.equals("absolute") || layout.equals("anchor");
    }

    public static boolean canResizeWidth(UiDocument doc, UiNode node) {
        String layout = parentLayout(doc, node);
        return !layout.equals("tabs") && !layout.equals("form") && !layout.equals(OTHER);
    }

    public static boolean canResizeHeight(UiDocument doc, UiNode node) {
        String layout = parentLayout(doc, node);
        return !layout.equals("tabs") && !layout.equals(OTHER);
    }

    public static boolean resizesFromAnyEdge(UiDocument doc, UiNode node) {
        return parentLayout(doc, node).equals("absolute");
    }

    public static List<String> layoutKeys(String parentLayout) {
        if (LINEAR.contains(parentLayout)) return List.of("weight", "fill", "width", "height", "margin", "crossAlign");
        return switch (parentLayout) {
            case "anchor" -> List.of("anchor", "offsetX", "offsetY", "width", "height", "fill");
            case "grid", "table" -> List.of("column", "row", "columnSpan", "rowSpan", "anchor", "fill", "width", "height", "margin");
            case "flow" -> List.of("lineBreak", "width", "height", "margin");
            case "form" -> List.of("height");
            default -> List.of();
        };
    }

    public static int[] position(UiDocument doc, UiNode node) {
        if (parentLayout(doc, node).equals("anchor")) {
            return new int[]{PropertySpec.asInt(node.layout().get("offsetX")), PropertySpec.asInt(node.layout().get("offsetY"))};
        }
        return new int[]{PropertySpec.asInt(node.prop("x")), PropertySpec.asInt(node.prop("y"))};
    }

    public static void setPosition(UiDocument doc, UiNode node, int x, int y) {
        if (parentLayout(doc, node).equals("anchor")) {
            if (!node.layout().containsKey("anchor")) node.layout("anchor", "top_left");
            node.layout("offsetX", x == 0 ? null : x);
            node.layout("offsetY", y == 0 ? null : y);
        } else {
            node.prop("x", x);
            node.prop("y", y);
        }
    }

    public static boolean sizesByProps(UiDocument doc, UiNode node) {
        String layout = parentLayout(doc, node);
        return layout.equals("absolute") || layout.equals(ROOT) && (node.props().containsKey("w") || node.props().containsKey("h"));
    }

    public static void setSize(UiDocument doc, UiNode node, int w, int h, boolean width, boolean height) {
        String layout = parentLayout(doc, node);
        if (layout.equals(ROOT) && !sizesByProps(doc, node)) {
            doc.size(width ? w : doc.width(), height ? h : doc.height());
        } else if (sizesByProps(doc, node)) {
            if (width) node.prop("w", w);
            if (height) node.prop("h", h);
        } else {
            if (width) node.layout("width", w);
            if (height) node.layout("height", h);
        }
    }

    public static List<Integer> pathOf(UiNode root, UiNode node) {
        List<Integer> path = new ArrayList<>();
        UiNode current = node;
        while (current != root) {
            UiNode parent = root.parentOf(current);
            if (parent == null) return List.of();
            path.add(0, parent.children().indexOf(current));
            current = parent;
        }
        return path;
    }

    @Nullable
    public static UiNode atPath(UiNode root, List<Integer> path) {
        UiNode current = root;
        for (int index : path) {
            if (current.children().isEmpty()) return current;
            current = current.children().get(Math.min(Math.max(0, index), current.children().size() - 1));
        }
        return current;
    }

    public static String uniqueId(UiNode root, String base) {
        String clean = base.replaceAll("[^A-Za-z0-9_]", "_");
        for (int i = 1; ; i++) {
            String id = clean + i;
            if (root.findById(id) == null) return id;
        }
    }

    public static boolean contains(UiNode ancestor, UiNode node) {
        if (ancestor == node) return true;
        for (UiNode child : ancestor.children()) {
            if (contains(child, node)) return true;
        }
        return false;
    }

    public static List<UiNode> topLevel(UiNode root, Collection<UiNode> nodes) {
        List<UiNode> out = new ArrayList<>();
        collectTopLevel(root, nodes, out);
        return out;
    }

    private static void collectTopLevel(UiNode node, Collection<UiNode> nodes, List<UiNode> out) {
        for (UiNode child : node.children()) {
            if (nodes.contains(child)) out.add(child);
            else collectTopLevel(child, nodes, out);
        }
    }

    public static List<UiNode> siblingsOf(UiNode root, @Nullable UiNode node) {
        UiNode parent = node == null || node == root ? root : root.parentOf(node);
        return parent == null ? List.of() : List.copyOf(parent.children());
    }

    public static boolean shiftAmongSiblings(UiNode root, List<UiNode> group, int delta) {
        Map<UiNode, Boolean> parents = new LinkedHashMap<>();
        for (UiNode node : group) {
            UiNode parent = root.parentOf(node);
            if (parent != null) parents.put(parent, true);
        }
        boolean changed = false;
        for (UiNode parent : parents.keySet()) {
            List<UiNode> children = parent.children();
            if (delta < 0) {
                for (int i = 1; i < children.size(); i++) {
                    if (group.contains(children.get(i)) && !group.contains(children.get(i - 1))) {
                        Collections.swap(children, i, i - 1);
                        changed = true;
                    }
                }
            } else {
                for (int i = children.size() - 2; i >= 0; i--) {
                    if (group.contains(children.get(i)) && !group.contains(children.get(i + 1))) {
                        Collections.swap(children, i, i + 1);
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    public static JsonElement nodesToJson(List<UiNode> nodes) {
        if (nodes.size() == 1) return nodes.get(0).toJson();
        JsonArray array = new JsonArray();
        for (UiNode node : nodes) array.add(node.toJson());
        return array;
    }

    public static List<UiNode> nodesFromJson(JsonElement json) {
        List<UiNode> out = new ArrayList<>();
        if (json.isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray()) {
                UiNode node = nodeFromJson(element);
                if (node == null) return List.of();
                out.add(node);
            }
            return out;
        }
        UiNode node = nodeFromJson(json);
        if (node != null) out.add(node);
        return out;
    }

    @Nullable
    private static UiNode nodeFromJson(JsonElement json) {
        if (!json.isJsonObject()) return null;
        JsonObject object = json.getAsJsonObject();
        if (object.has("root") && object.get("root").isJsonObject()) object = object.getAsJsonObject("root");
        return object.has("type") ? UiNode.fromJson(object) : null;
    }
}
