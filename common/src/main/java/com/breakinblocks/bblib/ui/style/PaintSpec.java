package com.breakinblocks.bblib.ui.style;

import com.breakinblocks.bblib.ui.color.Theme;
import com.breakinblocks.bblib.ui.render.Paint;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public sealed interface PaintSpec {
    @Nullable
    Paint resolve(Theme theme);

    JsonElement toJson();

    static PaintSpec color(String ref) {
        return new Solid(ref);
    }

    static PaintSpec gradient(String from, String to) {
        return new Gradient(from, to, false);
    }

    static PaintSpec horizontalGradient(String from, String to) {
        return new Gradient(from, to, true);
    }

    static PaintSpec dither(String from, String to, int steps) {
        return new Dither(from, to, steps);
    }

    static PaintSpec texture(ResourceLocation texture, int size, String tint) {
        return new Texture(texture, size, tint);
    }

    record Solid(String ref) implements PaintSpec {
        @Override
        @Nullable
        public Paint resolve(Theme theme) {
            if (ColorRef.isNone(ref)) return null;
            return Paint.solid(ColorRef.resolve(theme, ref));
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(ref);
        }
    }

    record Gradient(String from, String to, boolean horizontal) implements PaintSpec {
        @Override
        public Paint resolve(Theme theme) {
            return new Paint.Gradient(ColorRef.resolve(theme, from), ColorRef.resolve(theme, to), horizontal);
        }

        @Override
        public JsonElement toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("type", "gradient");
            json.addProperty("from", from);
            json.addProperty("to", to);
            if (horizontal) json.addProperty("direction", "horizontal");
            return json;
        }
    }

    record Dither(String from, String to, int steps) implements PaintSpec {
        @Override
        public Paint resolve(Theme theme) {
            return new Paint.Dither(ColorRef.resolve(theme, from), ColorRef.resolve(theme, to), steps);
        }

        @Override
        public JsonElement toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("type", "dither");
            json.addProperty("from", from);
            json.addProperty("to", to);
            json.addProperty("steps", steps);
            return json;
        }
    }

    record Texture(ResourceLocation texture, int size, String tint) implements PaintSpec {
        @Override
        public Paint resolve(Theme theme) {
            return new Paint.Texture(texture, size, ColorRef.resolve(theme, tint, 0xFFFFFFFF));
        }

        @Override
        public JsonElement toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("type", "texture");
            json.addProperty("texture", texture.toString());
            json.addProperty("size", size);
            json.addProperty("tint", tint);
            return json;
        }
    }

    @Nullable
    static PaintSpec fromJson(@Nullable JsonElement json) {
        if (json == null || json.isJsonNull()) return null;
        if (json.isJsonPrimitive()) return new Solid(json.getAsString());
        if (!json.isJsonObject()) return null;
        JsonObject obj = json.getAsJsonObject();
        String type = obj.has("type") ? obj.get("type").getAsString().toLowerCase(Locale.ROOT) : "color";
        return switch (type) {
            case "gradient" -> new Gradient(string(obj, "from", "none"), string(obj, "to", "none"),
                    string(obj, "direction", "vertical").equalsIgnoreCase("horizontal"));
            case "dither" -> new Dither(string(obj, "from", "none"), string(obj, "to", "none"), obj.has("steps") ? obj.get("steps").getAsInt() : 4);
            case "texture" -> new Texture(ResourceLocation.parse(string(obj, "texture", "minecraft:textures/block/stone.png")),
                    obj.has("size") ? obj.get("size").getAsInt() : 16, string(obj, "tint", "#FFFFFFFF"));
            default -> new Solid(string(obj, "color", "none"));
        };
    }

    private static String string(JsonObject obj, String key, String fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsString() : fallback;
    }
}
