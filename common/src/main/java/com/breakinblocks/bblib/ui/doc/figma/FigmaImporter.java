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
import java.util.LinkedHashMap;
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
        String stored = shared(frame, "document");
        if (stored != null) {
            try {
                JsonObject info = JsonParser.parseString(stored).getAsJsonObject();
                if (info.has("name")) name = info.get("name").getAsString();
            } catch (RuntimeException ignored) {
            }
        }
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
        String figmaType = string(json, "type", "");
        String name = string(json, "name", "");
        UiNode stored = pluginNode(json);
        if (stored == null && json.has("visible") && !json.get("visible").getAsBoolean()) return null;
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
        if (stored != null) {
            applyNamedTexts(node, json, figmaType);
        } else {
            applyText(node, json, figmaType);
        }
        if (stored == null) applyVariantProps(node, json, name);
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
            for (JsonObject child : flatten(children)) {
                UiNode converted = node(child, json, node, false);
                if (converted != null) node.child(converted);
            }
        }
        if (parentJson != null && parent != null) placeInParent(node, json, parentJson, parent, stored != null);
        return node;
    }

    @Nullable
    private static String shared(JsonObject json, String key) {
        if (!json.has("sharedPluginData") || !json.get("sharedPluginData").isJsonObject()) return null;
        JsonObject shared = json.getAsJsonObject("sharedPluginData");
        if (!shared.has(PLUGIN_NAMESPACE) || !shared.get(PLUGIN_NAMESPACE).isJsonObject()) return null;
        JsonElement value = shared.getAsJsonObject(PLUGIN_NAMESPACE).get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
    }

    private static boolean isHelper(JsonObject json) {
        return "1".equals(shared(json, "helper"));
    }

    private static List<JsonObject> flatten(List<JsonObject> children) {
        List<JsonObject> out = new ArrayList<>();
        for (JsonObject child : children) {
            if (!isHelper(child)) {
                out.add(child);
            } else if (!string(child, "type", "").equals("TEXT")) {
                out.addAll(flatten(children(child)));
            }
        }
        return out;
    }

    private static int sharedInt(JsonObject json, String key) {
        String value = shared(json, key);
        if (value == null) return 0;
        try {
            return (int) Math.round(Double.parseDouble(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Nullable
    private static UiNode pluginNode(JsonObject json) {
        String text = shared(json, PLUGIN_KEY);
        if (text == null) return null;
        try {
            JsonElement parsed = JsonParser.parseString(text);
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

    private void applyNamedTexts(UiNode node, JsonObject json, String figmaType) {
        WidgetType<?> type = WidgetTypes.get(node.type());
        if (type == null) return;
        if (figmaType.equals("TEXT")) {
            if (type.property("text") != null) node.prop("text", string(json, "characters", ""));
            return;
        }
        if (type.isContainer()) return;
        List<JsonObject> texts = new ArrayList<>();
        collectTextNodes(json, texts);
        for (JsonObject text : texts) {
            PropertySpec<?> spec = type.property(string(text, "name", ""));
            if (spec == null) continue;
            String value = string(text, "characters", "").strip();
            switch (spec.kind()) {
                case INT -> {
                    if (value.matches("-?\\d+")) node.prop(spec.name(), Integer.parseInt(value));
                }
                case DECIMAL -> {
                    if (value.matches("-?\\d+(\\.\\d+)?")) node.prop(spec.name(), Double.parseDouble(value));
                }
                case LIST -> node.prop(spec.name(), PropertySpec.asList(value));
                case BOOL, CHOICE -> {
                }
                default -> node.prop(spec.name(), value.isEmpty() ? null : value);
            }
        }
    }

    private static void collectTextNodes(JsonObject json, List<JsonObject> out) {
        for (JsonObject child : children(json)) {
            if (string(child, "type", "").equals("TEXT")) {
                out.add(child);
            } else {
                collectTextNodes(child, out);
            }
        }
    }

    private void applyText(UiNode node, JsonObject json, String figmaType) {
        String key = TEXT_PROPS.get(node.type());
        if (node.type().equals("cycle") || node.type().equals("dropdown")) {
            List<String> texts = new ArrayList<>();
            collectTexts(json, texts);
            if (!texts.isEmpty()) {
                node.prop("options", texts);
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
        if (figmaType.equals("TEXT") && (node.type().equals("label") || node.type().equals("text"))) {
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

    private static String figmaMode(JsonObject json) {
        String mode = string(json, "layoutMode", "NONE");
        return string(json, "layoutWrap", "NO_WRAP").equals("WRAP") ? mode + "_WRAP" : mode;
    }

    private void applyContainer(UiNode node, JsonObject json, boolean root, boolean stored) {
        WidgetType<?> type = WidgetTypes.get(node.type());
        if (type == null || type.property("layout") == null) return;
        String mode = string(json, "layoutMode", "NONE");
        boolean wrap = string(json, "layoutWrap", "NO_WRAP").equals("WRAP");
        int gap = px(number(json, "itemSpacing", 0));
        if (stored && figmaMode(json).equals(shared(json, "mode"))) {
            String layout = PropertySpec.asString(node.props().getOrDefault("layout", ""));
            if (layout.equals("vertical") || layout.equals("horizontal")) node.prop("gap", gap == 0 ? null : gap);
            return;
        }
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
        if (!stored && node.type().equals("panel") && !node.props().containsKey("chrome")) {
            if (root) {
                node.prop("chrome", "window");
            } else if (solidFill(json) != null) {
                node.prop("chrome", cornerRadius(json) > 0 && hasShadow(json) ? "card" : "panel");
            }
        }
    }

    private void applyVariantProps(UiNode node, JsonObject json, String name) {
        WidgetType<?> type = WidgetTypes.get(node.type());
        if (type == null) return;
        Map<String, String> pairs = new LinkedHashMap<>();
        int hash = name.indexOf('#');
        String head = hash >= 0 ? name.substring(0, hash) : name;
        for (String part : head.split(",")) {
            int eq = part.indexOf('=');
            if (eq > 0) pairs.put(part.substring(0, eq).strip(), part.substring(eq + 1).strip());
        }
        if (json.has("componentProperties") && json.get("componentProperties").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("componentProperties").entrySet()) {
                if (!entry.getValue().isJsonObject()) continue;
                JsonObject prop = entry.getValue().getAsJsonObject();
                if (!string(prop, "type", "").equals("VARIANT") || !prop.has("value")) continue;
                String key = entry.getKey();
                int at = key.indexOf('#');
                pairs.put(at >= 0 ? key.substring(0, at) : key, prop.get("value").getAsString());
            }
        }
        for (Map.Entry<String, String> pair : pairs.entrySet()) {
            String key = normalize(pair.getKey());
            String value = pair.getValue().strip().toLowerCase(Locale.ROOT);
            if (key.equals("size")) key = type.property("controlSize") != null ? "controlsize" : key;
            for (PropertySpec<?> spec : type.properties()) {
                if (!normalize(spec.name()).equals(key)) continue;
                switch (spec.kind()) {
                    case CHOICE -> {
                        String match = matchChoice(spec.options(), value);
                        if (match != null) node.prop(spec.name(), match);
                    }
                    case BOOL -> node.prop(spec.name(), value.equals("true") || value.equals("on") || value.equals("yes"));
                    case STRING -> node.prop(spec.name(), pair.getValue().strip());
                    default -> {
                    }
                }
            }
        }
        if (type.property("chrome") != null && !node.props().containsKey("chrome")) {
            String lower = normalize(name);
            if (lower.startsWith("card")) node.prop("chrome", "card");
            if (lower.startsWith("popover") || lower.startsWith("menu")) node.prop("chrome", "popover");
        }
    }

    @Nullable
    private static String matchChoice(List<String> choices, String value) {
        String key = normalize(value);
        for (String choice : choices) {
            if (normalize(choice).equals(key)) return choice;
        }
        Map<String, String> aliases = Map.of("small", "sm", "medium", "md", "large", "lg", "danger", "destructive", "solid", "primary", "tertiary", "ghost");
        String alias = aliases.get(key);
        return alias != null && choices.contains(alias) ? alias : null;
    }

    private static double cornerRadius(JsonObject json) {
        if (json.has("cornerRadius")) return number(json, "cornerRadius", 0);
        if (json.has("rectangleCornerRadii") && json.get("rectangleCornerRadii").isJsonArray()) {
            double max = 0;
            for (JsonElement element : json.getAsJsonArray("rectangleCornerRadii")) max = Math.max(max, element.getAsDouble());
            return max;
        }
        return 0;
    }

    private static boolean hasShadow(JsonObject json) {
        if (!json.has("effects") || !json.get("effects").isJsonArray()) return false;
        for (JsonElement element : json.getAsJsonArray("effects")) {
            if (!element.isJsonObject()) continue;
            JsonObject effect = element.getAsJsonObject();
            if (effect.has("visible") && !effect.get("visible").getAsBoolean()) continue;
            if (string(effect, "type", "").equals("DROP_SHADOW")) return true;
        }
        return false;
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
            if (parentLayout.equals("absolute") || parentLayout.isEmpty() || parentLayout.equals("anchor") || !auto) {
                int originX = sharedInt(parentJson, "originX");
                int originY = sharedInt(parentJson, "originY");
                int x = px(box.x - parentBox.x) - originX;
                int y = px(box.y - parentBox.y) - originY;
                int w = Math.max(1, px(box.w));
                int h = Math.max(1, px(box.h));
                if (parentLayout.equals("anchor")) {
                    placeAnchored(node, x, y, w, h, px(parentBox.w) - originX * 2, px(parentBox.h) - originY - originX, stored);
                } else {
                    node.prop("x", x);
                    node.prop("y", y);
                    node.prop("w", w);
                    node.prop("h", h);
                }
            }
            return;
        }
        boolean vertical = parentMode.equals("VERTICAL");
        String mainSizing = string(json, vertical ? "layoutSizingVertical" : "layoutSizingHorizontal", "");
        String crossSizing = string(json, vertical ? "layoutSizingHorizontal" : "layoutSizingVertical", "");
        if (stored) {
            if (mainSizing.equals("FIXED") && node.layout().containsKey(vertical ? "height" : "width")) {
                node.layout(vertical ? "height" : "width", Math.max(1, px(vertical ? box.h : box.w)));
            }
            if (crossSizing.equals("FIXED") && node.layout().containsKey(vertical ? "width" : "height")) {
                node.layout(vertical ? "width" : "height", Math.max(1, px(vertical ? box.w : box.h)));
            }
            return;
        }
        boolean grow = number(json, "layoutGrow", 0) > 0 || mainSizing.equals("FILL");
        boolean stretch = string(json, "layoutAlign", "").equals("STRETCH") || crossSizing.equals("FILL");
        if (grow) node.layout("weight", 1.0);
        if (stretch) node.layout("fill", true);
        int w = Math.max(1, px(box.w));
        int h = Math.max(1, px(box.h));
        if (!grow && !mainSizing.equals("HUG")) node.layout(vertical ? "height" : "width", vertical ? h : w);
        if (!stretch && !crossSizing.equals("HUG")) node.layout(vertical ? "width" : "height", vertical ? w : h);
    }

    private static void placeAnchored(UiNode node, int x, int y, int w, int h, int contentW, int contentH, boolean stored) {
        String anchor = PropertySpec.asString(node.layout().getOrDefault("anchor", "top_left"));
        int baseX = anchor.endsWith("right") ? contentW - w : anchor.endsWith("center") ? (contentW - w) / 2 : 0;
        int baseY = anchor.startsWith("bottom") ? contentH - h : anchor.startsWith("center") ? (contentH - h) / 2 : 0;
        if (!node.layout().containsKey("anchor")) node.layout("anchor", "top_left");
        node.layout("offsetX", x - baseX == 0 ? null : x - baseX);
        node.layout("offsetY", y - baseY == 0 ? null : y - baseY);
        node.props().remove("x");
        node.props().remove("y");
        WidgetType<?> type = WidgetTypes.get(node.type());
        boolean keepW = !stored || node.props().containsKey("w") || type == null || type.defaultWidth() != w;
        boolean keepH = !stored || node.props().containsKey("h") || type == null || type.defaultHeight() != h;
        if (keepW) node.prop("w", w);
        if (keepH) node.prop("h", h);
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
