package com.breakinblocks.bblib.ui.color;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.breakinblocks.bblib.ui.style.CornerMode;
import com.breakinblocks.bblib.ui.style.SurfacePresets;
import com.breakinblocks.bblib.ui.style.SurfaceState;
import com.breakinblocks.bblib.ui.style.SurfaceStyle;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public final class Theme {
    public static final String BORDER = "border";
    public static final String HEADER_HEIGHT = "header_height";
    public static final String TITLE_BAR_HEIGHT = "title_bar_height";
    public static final String PADDING = "padding";
    public static final String GAP = "gap";
    public static final String ROW_HEIGHT = "row_height";
    public static final String BUTTON_HEIGHT = "button_height";
    public static final String SCROLLBAR_WIDTH = "scrollbar_width";
    public static final String SLOT_SIZE = "slot_size";
    public static final String RESIZE_GRIP_SIZE = "resize_grip_size";
    public static final String TEXT_SHADOW = "text_shadow";
    public static final String UPPERCASE_HEADERS = "uppercase_headers";
    public static final String RADIUS = "radius";
    public static final String RADIUS_SM = "radius_sm";
    public static final String RADIUS_LG = "radius_lg";
    public static final String MOTION = "motion";
    public static final String BLUR_BACKGROUND = "blur_background";
    public static final String CORNER_MODE = "corner_mode";

    public enum Style {
        FLAT,
        BEVEL,
        SOFT,
        BRUTAL,
        GLASS
    }

    private final ResourceLocation id;
    private final Style style;
    private final float opacity;
    private final Map<ColorToken, Integer> colors;
    private final Map<String, Integer> metrics;
    @Nullable
    private final Skin skin;
    private final Map<String, SurfaceStyle> surfaces;
    @Nullable
    private final ResourceLocation font;
    private final Map<ColorToken, Integer> derived = new ConcurrentHashMap<>();
    private final Map<String, SurfaceStyle> surfaceCache = new ConcurrentHashMap<>();
    private final Map<String, SurfaceStyle.Resolved[]> resolvedCache = new ConcurrentHashMap<>();

    private Theme(ResourceLocation id, Style style, float opacity, Map<ColorToken, Integer> colors, Map<String, Integer> metrics, @Nullable Skin skin,
                  Map<String, SurfaceStyle> surfaces, @Nullable ResourceLocation font) {
        this.id = id;
        this.style = style;
        this.opacity = opacity;
        this.colors = Collections.unmodifiableMap(new LinkedHashMap<>(colors));
        this.metrics = Collections.unmodifiableMap(new LinkedHashMap<>(metrics));
        this.skin = skin;
        this.surfaces = Collections.unmodifiableMap(new LinkedHashMap<>(surfaces));
        this.font = font;
    }

    public ResourceLocation id() {
        return id;
    }

    public Style style() {
        return style;
    }

    public float opacity() {
        return opacity;
    }

    @Nullable
    public Skin skin() {
        return skin;
    }

    public boolean hasSkin() {
        return skin != null;
    }

    public int color(ColorToken token) {
        Integer value = colors.get(token);
        if (value != null) return value;
        Integer cached = derived.get(token);
        if (cached != null) return cached;
        Integer computed = DerivedTokens.derive(this, token);
        if (computed == null) return 0xFFFF00FF;
        derived.put(token, computed);
        return computed;
    }

    public int color(ColorToken token, int fallback) {
        Integer value = colors.get(token);
        if (value != null) return value;
        Integer computed = DerivedTokens.derive(this, token);
        return computed == null ? fallback : color(token);
    }

    @Nullable
    public ResourceLocation font() {
        return font;
    }

    public Map<String, SurfaceStyle> surfaceOverrides() {
        return surfaces;
    }

    public SurfaceStyle surface(String kind) {
        SurfaceStyle cached = surfaceCache.get(kind);
        if (cached != null) return cached;
        SurfaceStyle computed = computeSurface(kind, 0);
        surfaceCache.put(kind, computed);
        return computed;
    }

    private SurfaceStyle computeSurface(String kind, int depth) {
        SurfaceStyle own = SurfacePresets.forStyle(style).getOrDefault(kind, SurfaceStyle.EMPTY);
        SurfaceStyle override = surfaces.get(kind);
        if (override != null) own = own.merge(override);
        if (depth > 8) return own.withoutExtends();
        SurfaceStyle parent = SurfaceStyle.EMPTY;
        if (own.extendsKind() != null && !own.extendsKind().equals(kind)) {
            parent = computeSurface(own.extendsKind(), depth + 1);
        } else {
            int dot = kind.lastIndexOf('.');
            if (dot > 0) parent = computeSurface(kind.substring(0, dot), depth + 1);
        }
        return parent.merge(own.withoutExtends());
    }

    public boolean hasSurface(String kind) {
        return SurfacePresets.forStyle(style).containsKey(kind) || surfaces.containsKey(kind);
    }

    public SurfaceStyle.Resolved resolved(String kind, int flags) {
        SurfaceStyle.Resolved[] slots = resolvedCache.computeIfAbsent(kind, k -> new SurfaceStyle.Resolved[SurfaceState.COUNT]);
        int index = flags & (SurfaceState.COUNT - 1);
        SurfaceStyle.Resolved value = slots[index];
        if (value == null) {
            value = surface(kind).resolve(this, index);
            slots[index] = value;
        }
        return value;
    }

    public int radius(@Nullable String ref) {
        if (ref == null || ref.isEmpty()) return radius("md");
        char first = ref.charAt(0);
        if (Character.isDigit(first)) {
            try {
                return Integer.parseInt(ref);
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        int md = metric(RADIUS, switch (style) {
            case SOFT, GLASS -> 3;
            case BRUTAL -> 2;
            default -> 0;
        });
        return switch (ref) {
            case "none" -> 0;
            case "xs" -> md <= 0 ? 0 : 1;
            case "sm" -> metric(RADIUS_SM, md <= 0 ? 0 : Math.max(1, md - 1));
            case "lg" -> metric(RADIUS_LG, md <= 0 ? 0 : md + 2);
            case "xl" -> md <= 0 ? 0 : metric(RADIUS_LG, md + 2) + 2;
            case "full" -> 1000;
            default -> md;
        };
    }

    @Nullable
    public CornerMode cornerOverride() {
        int value = metric(CORNER_MODE, -1);
        if (value < 0 || value >= CornerMode.values().length) return null;
        return CornerMode.values()[value];
    }

    public int motion() {
        return metric(MOTION, 120);
    }

    public boolean blurBackground() {
        return flag(BLUR_BACKGROUND, false);
    }

    public boolean has(ColorToken token) {
        return colors.containsKey(token);
    }

    public int metric(String key, int fallback) {
        Integer value = metrics.get(key);
        return value == null ? fallback : value;
    }

    public boolean flag(String key, boolean fallback) {
        Integer value = metrics.get(key);
        return value == null ? fallback : value != 0;
    }

    public int border() {
        return metric(BORDER, 1);
    }

    public int headerHeight() {
        return metric(HEADER_HEIGHT, 11);
    }

    public int titleBarHeight() {
        return metric(TITLE_BAR_HEIGHT, 12);
    }

    public int padding() {
        return metric(PADDING, 4);
    }

    public int gap() {
        return metric(GAP, 2);
    }

    public int rowHeight() {
        return metric(ROW_HEIGHT, 12);
    }

    public int buttonHeight() {
        return metric(BUTTON_HEIGHT, 14);
    }

    public int scrollbarWidth() {
        return metric(SCROLLBAR_WIDTH, 4);
    }

    public int slotSize() {
        return metric(SLOT_SIZE, 18);
    }

    public int resizeGripSize() {
        return metric(RESIZE_GRIP_SIZE, 6);
    }

    public boolean textShadow() {
        return flag(TEXT_SHADOW, false);
    }

    public boolean uppercaseHeaders() {
        return flag(UPPERCASE_HEADERS, false);
    }

    public Map<ColorToken, Integer> colors() {
        return colors;
    }

    public Map<String, Integer> metrics() {
        return metrics;
    }

    public Theme withOpacity(float newOpacity) {
        return new Theme(id, style, newOpacity, colors, metrics, skin, surfaces, font);
    }

    public Theme withColor(ColorToken token, int color) {
        return derive(id).color(token, color).build();
    }

    public Theme mapColors(Function<Integer, Integer> mapper) {
        Builder builder = derive(id);
        colors.forEach((token, color) -> builder.color(token, mapper.apply(color)));
        return builder.build();
    }

    public Builder derive(ResourceLocation newId) {
        Builder builder = new Builder(newId);
        builder.style = style;
        builder.opacity = opacity;
        builder.colors.putAll(colors);
        builder.metrics.putAll(metrics);
        builder.skin = skin;
        builder.surfaces.putAll(surfaces);
        builder.font = font;
        return builder;
    }

    public static Builder builder(ResourceLocation id) {
        return new Builder(id);
    }

    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("style", style.name().toLowerCase(Locale.ROOT));
        root.addProperty("opacity", opacity);
        JsonObject colorObj = new JsonObject();
        colors.forEach((token, color) -> colorObj.addProperty(token.name(), Colors.toHex(color)));
        root.add("colors", colorObj);
        JsonObject metricObj = new JsonObject();
        metrics.forEach(metricObj::addProperty);
        root.add("metrics", metricObj);
        if (skin != null) {
            root.add("skin", skin.toJson());
        }
        if (font != null) {
            root.addProperty("font", font.toString());
        }
        if (!surfaces.isEmpty()) {
            JsonObject surfaceObj = new JsonObject();
            surfaces.forEach((kind, surface) -> surfaceObj.add(kind, surface.toJson()));
            root.add("surfaces", surfaceObj);
        }
        return root;
    }

    public static Theme fromJson(ResourceLocation id, JsonObject json, @Nullable Theme parent) {
        Builder builder = parent != null ? parent.derive(id) : builder(id);
        if (json.has("style")) {
            String styleName = json.get("style").getAsString();
            builder.style(Style.valueOf(styleName.toUpperCase(Locale.ROOT)));
        }
        if (json.has("opacity")) {
            builder.opacity(json.get("opacity").getAsFloat());
        }
        if (json.has("corners") && json.get("corners").isJsonPrimitive()) {
            String mode = json.get("corners").getAsString();
            if (mode.equalsIgnoreCase("auto") || mode.isBlank()) {
                builder.metrics.remove(CORNER_MODE);
            } else {
                builder.metric(CORNER_MODE, CornerMode.parse(mode, CornerMode.PIXEL).ordinal());
            }
        }
        if (json.has("seed") && json.get("seed").isJsonObject()) {
            ThemeSeed.fromJson(json.getAsJsonObject("seed")).apply(builder);
        }
        if (json.has("font")) {
            JsonElement fontElement = json.get("font");
            builder.font(fontElement.isJsonNull() || fontElement.getAsString().isBlank() ? null : ResourceLocation.parse(fontElement.getAsString()));
        }
        if (json.has("surfaces") && json.get("surfaces").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("surfaces").entrySet()) {
                if (entry.getValue().isJsonNull()) {
                    builder.surfaces.remove(entry.getKey());
                } else if (entry.getValue().isJsonObject()) {
                    builder.surface(entry.getKey(), SurfaceStyle.fromJson(entry.getValue().getAsJsonObject()));
                }
            }
        }
        if (json.has("colors") && json.get("colors").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("colors").entrySet()) {
                JsonElement value = entry.getValue();
                int color;
                if (value.isJsonPrimitive() && ((JsonPrimitive) value).isNumber()) {
                    color = value.getAsInt();
                } else {
                    color = Colors.parse(value.getAsString(), 0xFFFF00FF);
                }
                builder.color(ColorToken.of(entry.getKey()), color);
            }
        }
        if (json.has("metrics") && json.get("metrics").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("metrics").entrySet()) {
                JsonElement value = entry.getValue();
                if (value.isJsonPrimitive() && ((JsonPrimitive) value).isBoolean()) {
                    builder.metric(entry.getKey(), value.getAsBoolean() ? 1 : 0);
                } else {
                    builder.metric(entry.getKey(), value.getAsInt());
                }
            }
        }
        if (json.has("skin")) {
            JsonElement skinElement = json.get("skin");
            if (skinElement.isJsonNull()) {
                builder.skin(null);
            } else if (skinElement.isJsonObject()) {
                builder.skin(Skin.fromJson(skinElement.getAsJsonObject(), builder.skin));
            }
        }
        return builder.build();
    }

    public static final class Builder {
        private final ResourceLocation id;
        private Style style = Style.FLAT;
        private float opacity = 1f;
        private final Map<ColorToken, Integer> colors = new LinkedHashMap<>();
        private final Map<String, Integer> metrics = new LinkedHashMap<>();
        @Nullable
        private Skin skin;
        private final Map<String, SurfaceStyle> surfaces = new LinkedHashMap<>();
        @Nullable
        private ResourceLocation font;

        private Builder(ResourceLocation id) {
            this.id = id;
        }

        public Builder style(Style style) {
            this.style = style;
            return this;
        }

        public Style currentStyle() {
            return style;
        }

        public Builder surface(String kind, SurfaceStyle surface) {
            SurfaceStyle existing = surfaces.get(kind);
            surfaces.put(kind, existing == null ? surface : existing.merge(surface));
            return this;
        }

        public Builder surface(String kind, SurfaceStyle.Builder surface) {
            return surface(kind, surface.build());
        }

        public Builder font(@Nullable ResourceLocation font) {
            this.font = font;
            return this;
        }

        public Builder opacity(float opacity) {
            this.opacity = Math.max(0f, Math.min(1f, opacity));
            return this;
        }

        public Builder color(ColorToken token, int color) {
            colors.put(token, color);
            return this;
        }

        public Builder metric(String key, int value) {
            metrics.put(key, value);
            return this;
        }

        public Builder flag(String key, boolean value) {
            metrics.put(key, value ? 1 : 0);
            return this;
        }

        public Builder skin(@Nullable Skin skin) {
            this.skin = skin;
            return this;
        }

        public Theme build() {
            return new Theme(id, style, opacity, colors, metrics, skin, surfaces, font);
        }
    }
}
