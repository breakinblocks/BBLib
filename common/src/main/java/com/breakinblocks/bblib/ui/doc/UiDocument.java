package com.breakinblocks.bblib.ui.doc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class UiDocument {
    public static final int FORMAT = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private String name;
    private int width;
    private int height;
    private UiNode root;

    public UiDocument(String name, int width, int height, UiNode root) {
        this.name = name;
        this.width = width;
        this.height = height;
        this.root = root;
    }

    public static UiDocument blank(String name) {
        UiNode root = new UiNode("window").id("root").prop("title", name).prop("layout", "vertical").prop("gap", 4).prop("padding", 4);
        return new UiDocument(name, 240, 160, root);
    }

    public String name() {
        return name;
    }

    public UiDocument name(String name) {
        this.name = name;
        return this;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public UiDocument size(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        return this;
    }

    public UiNode root() {
        return root;
    }

    public UiDocument root(UiNode root) {
        this.root = root;
        return this;
    }

    public UiDocument copy() {
        return new UiDocument(name, width, height, root.copy());
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("format", FORMAT);
        json.addProperty("name", name);
        json.addProperty("width", width);
        json.addProperty("height", height);
        json.add("root", root.toJson());
        return json;
    }

    public String toJsonString() {
        return GSON.toJson(toJson());
    }

    public static UiDocument fromJson(JsonObject json) {
        String name = json.has("name") ? json.get("name").getAsString() : "Untitled";
        int width = json.has("width") ? json.get("width").getAsInt() : 240;
        int height = json.has("height") ? json.get("height").getAsInt() : 160;
        UiNode root = json.has("root") ? UiNode.fromJson(json.getAsJsonObject("root")) : new UiNode("panel");
        return new UiDocument(name, width, height, root);
    }

    public static UiDocument fromJsonString(String text) {
        return fromJson(JsonParser.parseString(text).getAsJsonObject());
    }
}
