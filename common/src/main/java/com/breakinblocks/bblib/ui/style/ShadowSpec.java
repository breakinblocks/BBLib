package com.breakinblocks.bblib.ui.style;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public record ShadowSpec(String name, int x, int y, int blur, int spread, String color) {
    public static final ShadowSpec NONE = new ShadowSpec("none", 0, 0, 0, 0, "none");
    public static final ShadowSpec HARD = new ShadowSpec("hard", 1, 1, 0, 0, "shadow");
    public static final ShadowSpec HARD_2 = new ShadowSpec("hard_2", 2, 2, 0, 0, "shadow");
    public static final ShadowSpec HARD_3 = new ShadowSpec("hard_3", 3, 3, 0, 0, "shadow");
    public static final ShadowSpec DROP = new ShadowSpec("drop", 0, 1, 0, 0, "shadow");
    public static final ShadowSpec SM = new ShadowSpec("sm", 0, 1, 1, 0, "shadow/60");
    public static final ShadowSpec MD = new ShadowSpec("md", 0, 2, 3, 0, "shadow/70");
    public static final ShadowSpec LG = new ShadowSpec("lg", 0, 3, 5, 0, "shadow/80");
    public static final ShadowSpec GLOW = new ShadowSpec("glow", 0, 0, 3, 0, "primary/40");

    public boolean isNone() {
        return this == NONE || ColorRef.isNone(color) || (x == 0 && y == 0 && blur == 0 && spread == 0);
    }

    public static ShadowSpec named(String name) {
        return switch (name.strip().toLowerCase(Locale.ROOT)) {
            case "hard", "hard_1" -> HARD;
            case "hard_2" -> HARD_2;
            case "hard_3" -> HARD_3;
            case "drop" -> DROP;
            case "sm" -> SM;
            case "md" -> MD;
            case "lg" -> LG;
            case "glow" -> GLOW;
            default -> NONE;
        };
    }

    public JsonElement toJson() {
        if (!name.isEmpty() && named(name) == this) return new JsonPrimitive(name);
        JsonObject json = new JsonObject();
        json.addProperty("x", x);
        json.addProperty("y", y);
        json.addProperty("blur", blur);
        json.addProperty("spread", spread);
        json.addProperty("color", color);
        return json;
    }

    @Nullable
    public static ShadowSpec fromJson(@Nullable JsonElement json) {
        if (json == null || json.isJsonNull()) return null;
        if (json.isJsonPrimitive()) return named(json.getAsString());
        if (!json.isJsonObject()) return null;
        JsonObject obj = json.getAsJsonObject();
        ShadowSpec base = obj.has("preset") ? named(obj.get("preset").getAsString()) : NONE;
        return new ShadowSpec("",
                obj.has("x") ? obj.get("x").getAsInt() : base.x,
                obj.has("y") ? obj.get("y").getAsInt() : base.y,
                obj.has("blur") ? obj.get("blur").getAsInt() : base.blur,
                obj.has("spread") ? obj.get("spread").getAsInt() : base.spread,
                obj.has("color") ? obj.get("color").getAsString() : (base == NONE ? "shadow" : base.color));
    }
}
