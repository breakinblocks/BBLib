package com.breakinblocks.bblib.ui.doc.figma;

import com.breakinblocks.bblib.ui.doc.PropertySpec;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetType;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class FigmaImporter {
    public static final String PLUGIN_NAMESPACE = "bblib";
    public static final String PLUGIN_KEY = "node";

    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("input", "textfield"),
            Map.entry("textinput", "textfield"),
            Map.entry("checkbox", "checkbox"),
            Map.entry("toggle", "checkbox"),
            Map.entry("select", "dropdown"),
            Map.entry("combobox", "dropdown"),
            Map.entry("divider", "separator"),
            Map.entry("progressbar", "progress"),
            Map.entry("tabs", "tabs"),
            Map.entry("scrollview", "scroll"),
            Map.entry("icon", "image"));

    private static final Map<String, String> TEXT_PROPS = Map.ofEntries(
            Map.entry("label", "text"),
            Map.entry("text", "text"),
            Map.entry("section", "text"),
            Map.entry("button", "label"),
            Map.entry("checkbox", "label"),
            Map.entry("slider", "label"),
            Map.entry("textfield", "hint"),
            Map.entry("textarea", "placeholder"),
            Map.entry("intfield", "value"),
            Map.entry("decimalfield", "value"));

    private final int scale;

    private FigmaImporter(int scale) {
        this.scale = Math.max(1, scale);
    }

    public static UiDocument convert(JsonObject frame, int scale) {
        return new FigmaImporter(scale).document(frame);
    }

    private UiDocument document(JsonObject frame) {
        Box box = box(frame);
        UiNode root = node(frame, null, null, true);
        if (root == null) root = new UiNode("panel");
        root.props().remove("x");
        root.props().remove("y");
        root.props().remove("w");
        root.props().remove("h");
        root.layout().clear();
        String name = string(frame, "name", "Figma import");
        return new UiDocument(name, Math.max(16, px(box.w)), Math.max(16, px(box.h)), root);
    }

    private record Box(double x, double y, double w, double h) {
    }

    private static Box box(JsonObject node) {
        JsonObject b = node.has("absoluteBoundingBox") && node.get("absoluteBoundingBox").isJsonObject()
                ? node.getAsJsonObject("absoluteBoundingBox") : new JsonObject();
        return new Box(number(b, "x", 0), number(b, "y", 0), number(b, "width", 0), number(b, "height", 0));
    }

    private int px(double value) {
        return (int) Math.round(value / scale);
    }

    @Nullable
    private UiNode node(JsonObject json, @Nullable JsonObject parentJson, @Nullable UiNode parent, boolean root) {
        if (json.has("visible") && !json.get("visible").getAsBoolean()) return null;
        String figmaType = string(json, "type", "");
        String name = string(json, "name", "");
        UiNode stored = pluginNode(json);
        String explicit = explicitType(name, figmaType);
        String id = idFrom(name);
        UiNode node;
        if (stored != null) {
            node = stored;
            node.children().clear();
            if (id != null) node.id(id);
        } else {
            String type = explicit != null ? explicit : inferType(json, figmaType, root);
            if (type == null) return null;
            node = new UiNode(type);
            if (id != null) node.id(id);
        }
        WidgetType<?> widgetType = WidgetTypes.get(node.type());
        boolean container = widgetType != null && widgetType.isContainer();
        applyText(node, json, figmaType, stored != null);
        if (container) {
            applyContainer(node, json, root, stored != null);
            List<JsonObject> children = children(json);
            if (node.type().equals("window")) {
                for (JsonObject child : children) {
                    if (string(child, "type", "").equals("TEXT") && string(child, "name", "").equalsIgnoreCase("title")) {
                        node.prop("title", string(child, "characters", ""));
                    }
                }
                children.removeIf(c -> string(c, "type", "").equals("TEXT") && string(c, "name", "").equalsIgnoreCase("title"));
            }
            for (JsonObject child : children) {
                UiNode converted = node(child, json, node, false);
                if (converted != null) node.child(converted);
            }
        }
        if (parentJson != null && parent != null) placeInParent(node, json, parentJson, parent, stored != null);
        return node;
    }

    @Nullable
    private static UiNode pluginNode(JsonObject json) {
        if (!json.has("sharedPluginData") || !json.get("sharedPluginData").isJsonObject()) return null;
        JsonObject shared = json.getAsJsonObject("sharedPluginData");
        if (!shared.has(PLUGIN_NAMESPACE) || !shared.get(PLUGIN_NAMESPACE).isJsonObject()) return null;
        JsonObject data = shared.getAsJsonObject(PLUGIN_NAMESPACE);
        if (!data.has(PLUGIN_KEY)) return null;
        try {
            JsonElement parsed = JsonParser.parseString(data.get(PLUGIN_KEY).getAsString());
            if (!parsed.isJsonObject() || !parsed.getAsJsonObject().has("type")) return null;
            return UiNode.fromJson(parsed.getAsJsonObject());
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Nullable
    public static String explicitType(String name, String figmaType) {
        int hash = name.indexOf('#');
        if (figmaType.equals("TEXT") && hash < 0) return null;
        String head = hash >= 0 ? name.substring(0, hash) : name;
        for (char stop : new char[]{'/', ',', '=', '('}) {
            int at = head.indexOf(stop);
            if (at >= 0) head = head.substring(0, at);
        }
        String key = normalize(head);
        if (key.isEmpty()) return null;
        for (WidgetType<?> type : WidgetTypes.all()) {
            if (normalize(type.name()).equals(key) || normalize(type.displayName()).equals(key)) return type.name();
        }
        String alias = ALIASES.get(key);
        return alias != null && WidgetTypes.get(alias) != null ? alias : null;
    }

    @Nullable
    public static String idFrom(String name) {
        int hash = name.indexOf('#');
        if (hash < 0) return null;
        String id = name.substring(hash + 1).strip().replaceAll("[^A-Za-z0-9_.-]", "_");
        return id.isEmpty() ? null : id;
    }

    private static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    @Nullable
    private static String inferType(JsonObject json, String figmaType, boolean root) {
        Box box = box(json);
        return switch (figmaType) {
            case "TEXT" -> {
                String text = string(json, "characters", "");
                String autoResize = json.has("style") && json.get("style").isJsonObject() ? string(json.getAsJsonObject("style"), "textAutoResize", "") : "";
                yield text.contains("\n") || autoResize.equals("HEIGHT") ? "text" : "label";
            }
            case "FRAME", "GROUP", "COMPONENT", "COMPONENT_SET", "INSTANCE", "SECTION" -> "panel";
            case "LINE" -> "separator";
            case "RECTANGLE" -> box.w <= 3 || box.h <= 3 ? "separator" : "panel";
            case "VECTOR", "ELLIPSE", "STAR", "POLYGON", "BOOLEAN_OPERATION", "REGULAR_POLYGON" -> "spacer";
            default -> root ? "panel" : null;
        };
    }

    private void applyText(UiNode node, JsonObject json, String figmaType, boolean stored) {
        String key = TEXT_PROPS.get(node.type());
        if (node.type().equals("cycle") || node.type().equals("dropdown")) {
            List<String> texts = new ArrayList<>();
            collectTexts(json, texts);
            if (!texts.isEmpty()) {
                if (!stored || texts.size() > 1) node.prop("options", texts);
                node.prop("value", texts.get(0));
            }
            return;
        }
        if (key == null) return;
        String text = figmaType.equals("TEXT") ? string(json, "characters", "") : firstText(json);
        if (text == null) return;
        if (key.equals("value")) {
            if (text.strip().matches("-?\\d+(\\.\\d+)?")) node.prop("value", node.type().equals("intfield")
                    ? (Object) (int) Math.round(Double.parseDouble(text.strip())) : (Object) Double.parseDouble(text.strip()));
            return;
        }
        node.prop(key, text);
        if (!stored && figmaType.equals("TEXT") && (node.type().equals("label") || node.type().equals("text"))) {
            String color = accentColor(json);
            if (color != null) node.prop("color", color);
        }
    }

    @Nullable
    private static String firstText(JsonObject json) {
        for (JsonObject child : children(json)) {
            if (child.has("visible") && !child.get("visible").getAsBoolean()) continue;
            if (string(child, "type", "").equals("TEXT")) return string(child, "characters", "");
            String nested = firstText(child);
            if (nested != null) return nested;
        }
        return null;
    }

    private static void collectTexts(JsonObject json, List<String> out) {
        if (string(json, "type", "").equals("TEXT")) {
            String text = string(json, "characters", "").strip();
            if (!text.isEmpty()) out.add(text);
            return;
        }
        for (JsonObject child : children(json)) collectTexts(child, out);
    }

    @Nullable
    private static String accentColor(JsonObject json) {
        JsonObject color = solidFill(json);
        if (color == null) return null;
        double r = number(color, "r", 0), g = number(color, "g", 0), b = number(color, "b", 0);
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (max - min < 0.15) return null;
        return String.format(Locale.ROOT, "#%02X%02X%02X", (int) Math.round(r * 255), (int) Math.round(g * 255), (int) Math.round(b * 255));
    }

    @Nullable
    private static JsonObject solidFill(JsonObject json) {
        if (!json.has("fills") || !json.get("fills").isJsonArray()) return null;
        for (JsonElement element : json.getAsJsonArray("fills")) {
            if (!element.isJsonObject()) continue;
            JsonObject fill = element.getAsJsonObject();
            if (fill.has("visible") && !fill.get("visible").getAsBoolean()) continue;
            if (string(fill, "type", "").equals("SOLID") && fill.has("color") && fill.get("color").isJsonObject()) {
                return fill.getAsJsonObject("color");
            }
        }
        return null;
    }

    private void applyContainer(UiNode node, JsonObject json, boolean root, boolean stored) {
        WidgetType<?> type = WidgetTypes.get(node.type());
        if (type == null || type.property("layout") == null) return;
        String mode = string(json, "layoutMode", "NONE");
        boolean wrap = string(json, "layoutWrap", "NO_WRAP").equals("WRAP");
        int gap = px(number(json, "itemSpacing", 0));
        switch (mode) {
            case "VERTICAL", "HORIZONTAL" -> {
                node.prop("layout", wrap ? "flow" : mode.toLowerCase(Locale.ROOT));
                node.prop("gap", gap == 0 ? null : gap);
                node.prop("mainAlign", align(string(json, "primaryAxisAlignItems", "MIN")));
                node.prop("crossAlign", align(string(json, "counterAxisAlignItems", "MIN")));
            }
            case "GRID" -> {
                node.prop("layout", "grid");
                node.prop("columns", Math.max(1, (int) number(json, "gridColumnCount", 2)));
                node.prop("rows", Math.max(1, (int) number(json, "gridRowCount", 1)));
                int rowGap = px(number(json, "gridRowGap", gap));
                node.prop("gap", rowGap == 0 ? null : rowGap);
            }
            default -> node.prop("layout", "absolute");
        }
        int padding = px((number(json, "paddingLeft", 0) + number(json, "paddingRight", 0) + number(json, "paddingTop", 0) + number(json, "paddingBottom", 0)) / 4);
        node.prop("padding", padding == 0 ? null : padding);
        if (!stored && node.type().equals("panel")) {
            if (root) {
                node.prop("chrome", "window");
            } else if (solidFill(json) != null) {
                node.prop("chrome", "panel");
            }
        }
    }

    @Nullable
    private static String align(String figma) {
        return switch (figma) {
            case "CENTER" -> "center";
            case "MAX" -> "end";
            default -> null;
        };
    }

    private void placeInParent(UiNode node, JsonObject json, JsonObject parentJson, UiNode parent, boolean stored) {
        String parentLayout = PropertySpec.asString(parent.props().getOrDefault("layout", ""));
        Box box = box(json);
        Box parentBox = box(parentJson);
        String parentMode = string(parentJson, "layoutMode", "NONE");
        boolean auto = parentMode.equals("VERTICAL") || parentMode.equals("HORIZONTAL");
        if (parent.type().equals("tabs")) {
            if (!node.layout().containsKey("tab")) node.layout("tab", string(json, "name", "Tab").replaceAll("#.*$", "").strip());
            return;
        }
        if (parent.type().equals("form")) {
            if (!stored && !node.type().equals("section")) node.layout("height", Math.max(1, px(box.h)));
            return;
        }
        if (!auto || string(json, "layoutPositioning", "AUTO").equals("ABSOLUTE")) {
            if (parentLayout.equals("absolute") || parentLayout.isEmpty() || !auto) {
                node.prop("x", px(box.x - parentBox.x));
                node.prop("y", px(box.y - parentBox.y));
                node.prop("w", Math.max(1, px(box.w)));
                node.prop("h", Math.max(1, px(box.h)));
            }
            return;
        }
        if (stored) return;
        boolean vertical = parentMode.equals("VERTICAL");
        String mainSizing = string(json, vertical ? "layoutSizingVertical" : "layoutSizingHorizontal", "");
        String crossSizing = string(json, vertical ? "layoutSizingHorizontal" : "layoutSizingVertical", "");
        boolean grow = number(json, "layoutGrow", 0) > 0 || mainSizing.equals("FILL");
        boolean stretch = string(json, "layoutAlign", "").equals("STRETCH") || crossSizing.equals("FILL");
        if (grow) node.layout("weight", 1.0);
        if (stretch) node.layout("fill", true);
        int w = Math.max(1, px(box.w));
        int h = Math.max(1, px(box.h));
        if (!grow && !mainSizing.equals("HUG")) node.layout(vertical ? "height" : "width", vertical ? h : w);
        if (!stretch && !crossSizing.equals("HUG")) node.layout(vertical ? "width" : "height", vertical ? w : h);
    }

    private static List<JsonObject> children(JsonObject json) {
        List<JsonObject> out = new ArrayList<>();
        if (json.has("children") && json.get("children").isJsonArray()) {
            JsonArray array = json.getAsJsonArray("children");
            for (JsonElement element : array) {
                if (element.isJsonObject()) out.add(element.getAsJsonObject());
            }
        }
        return out;
    }

    private static String string(JsonObject json, String key, String fallback) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : fallback;
    }

    private static double number(JsonObject json, String key, double fallback) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber() ? element.getAsDouble() : fallback;
    }
}
