package com.breakinblocks.bblib.ui.doc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class UiNode {
    private String type;
    @Nullable
    private String id;
    private final Map<String, Object> props = new LinkedHashMap<>();
    private final Map<String, Object> layout = new LinkedHashMap<>();
    private final List<UiNode> children = new ArrayList<>();

    public UiNode(String type) {
        this.type = type;
    }

    public String type() {
        return type;
    }

    public UiNode type(String type) {
        this.type = type;
        return this;
    }

    @Nullable
    public String id() {
        return id;
    }

    public UiNode id(@Nullable String id) {
        this.id = id == null || id.isBlank() ? null : id;
        return this;
    }

    public Map<String, Object> props() {
        return props;
    }

    public Map<String, Object> layout() {
        return layout;
    }

    public List<UiNode> children() {
        return children;
    }

    public UiNode prop(String key, @Nullable Object value) {
        if (value == null) props.remove(key);
        else props.put(key, value);
        return this;
    }

    public UiNode layout(String key, @Nullable Object value) {
        if (value == null) layout.remove(key);
        else layout.put(key, value);
        return this;
    }

    public UiNode child(UiNode child) {
        children.add(child);
        return this;
    }

    @Nullable
    public Object prop(String key) {
        return props.get(key);
    }

    public UiNode copy() {
        UiNode copy = new UiNode(type).id(id);
        props.forEach((k, v) -> copy.props.put(k, v instanceof List<?> list ? new ArrayList<>(list) : v));
        layout.forEach((k, v) -> copy.layout.put(k, v instanceof List<?> list ? new ArrayList<>(list) : v));
        for (UiNode child : children) {
            copy.children.add(child.copy());
        }
        return copy;
    }

    @Nullable
    public UiNode findById(String wanted) {
        if (wanted.equals(id)) return this;
        for (UiNode child : children) {
            UiNode found = child.findById(wanted);
            if (found != null) return found;
        }
        return null;
    }

    @Nullable
    public UiNode parentOf(UiNode target) {
        for (UiNode child : children) {
            if (child == target) return this;
            UiNode found = child.parentOf(target);
            if (found != null) return found;
        }
        return null;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        if (id != null) json.addProperty("id", id);
        if (!props.isEmpty()) json.add("props", mapToJson(props));
        if (!layout.isEmpty()) json.add("layout", mapToJson(layout));
        if (!children.isEmpty()) {
            JsonArray array = new JsonArray();
            for (UiNode child : children) {
                array.add(child.toJson());
            }
            json.add("children", array);
        }
        return json;
    }

    public static UiNode fromJson(JsonObject json) {
        UiNode node = new UiNode(json.has("type") ? json.get("type").getAsString() : "panel");
        if (json.has("id")) node.id(json.get("id").getAsString());
        if (json.has("props")) readMap(json.getAsJsonObject("props"), node.props);
        if (json.has("layout")) readMap(json.getAsJsonObject("layout"), node.layout);
        if (json.has("children")) {
            for (JsonElement element : json.getAsJsonArray("children")) {
                if (element.isJsonObject()) node.children.add(fromJson(element.getAsJsonObject()));
            }
        }
        return node;
    }

    private static JsonObject mapToJson(Map<String, Object> map) {
        JsonObject json = new JsonObject();
        map.forEach((key, value) -> json.add(key, toJson(value)));
        return json;
    }

    private static JsonElement toJson(Object value) {
        if (value instanceof Boolean b) return new JsonPrimitive(b);
        if (value instanceof Number n) return new JsonPrimitive(n);
        if (value instanceof List<?> list) {
            JsonArray array = new JsonArray();
            for (Object item : list) array.add(String.valueOf(item));
            return array;
        }
        return new JsonPrimitive(String.valueOf(value));
    }

    private static void readMap(JsonObject json, Map<String, Object> into) {
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            Object value = fromJson(entry.getValue());
            if (value != null) into.put(entry.getKey(), value);
        }
    }

    @Nullable
    private static Object fromJson(JsonElement element) {
        if (element.isJsonArray()) {
            List<String> list = new ArrayList<>();
            for (JsonElement item : element.getAsJsonArray()) list.add(item.getAsString());
            return list;
        }
        if (!element.isJsonPrimitive()) return null;
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (primitive.isBoolean()) return primitive.getAsBoolean();
        if (primitive.isNumber()) {
            double d = primitive.getAsDouble();
            return d == Math.rint(d) && Math.abs(d) < Integer.MAX_VALUE ? (Object) (int) d : (Object) d;
        }
        return primitive.getAsString();
    }
}
