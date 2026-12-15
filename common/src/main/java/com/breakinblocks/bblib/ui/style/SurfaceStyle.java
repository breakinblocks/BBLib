package com.breakinblocks.bblib.ui.style;

import com.breakinblocks.bblib.ui.color.Theme;
import com.breakinblocks.bblib.ui.render.Corners;
import com.breakinblocks.bblib.ui.render.Paint;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SurfaceStyle {
    public static final SurfaceStyle EMPTY = builder().build();

    @Nullable final String extendsKind;
    @Nullable final PaintSpec fill;
    @Nullable final PaintSpec pattern;
    @Nullable final String tint;
    @Nullable final String border;
    @Nullable final Integer borderWidth;
    @Nullable final String innerBorder;
    @Nullable final String bevelLight;
    @Nullable final String bevelDark;
    @Nullable final String highlight;
    @Nullable final String lowlight;
    @Nullable final String radius;
    @Nullable final CornerMode corners;
    @Nullable final Integer round;
    @Nullable final ShadowSpec shadow;
    @Nullable final String ring;
    @Nullable final Integer ringWidth;
    @Nullable final Integer ringOffset;
    @Nullable final Integer offsetX;
    @Nullable final Integer offsetY;
    @Nullable final Float opacity;
    @Nullable final String text;
    @Nullable final Boolean textShadow;
    @Nullable final ResourceLocation sprite;
    @Nullable final Boolean glint;
    final Map<String, SurfaceStyle> states;
    private final SurfaceStyle[] flattened = new SurfaceStyle[SurfaceState.COUNT];

    private SurfaceStyle(Builder b) {
        this.extendsKind = b.extendsKind;
        this.fill = b.fill;
        this.pattern = b.pattern;
        this.tint = b.tint;
        this.border = b.border;
        this.borderWidth = b.borderWidth;
        this.innerBorder = b.innerBorder;
        this.bevelLight = b.bevelLight;
        this.bevelDark = b.bevelDark;
        this.highlight = b.highlight;
        this.lowlight = b.lowlight;
        this.radius = b.radius;
        this.corners = b.corners;
        this.round = b.round;
        this.shadow = b.shadow;
        this.ring = b.ring;
        this.ringWidth = b.ringWidth;
        this.ringOffset = b.ringOffset;
        this.offsetX = b.offsetX;
        this.offsetY = b.offsetY;
        this.opacity = b.opacity;
        this.text = b.text;
        this.textShadow = b.textShadow;
        this.sprite = b.sprite;
        this.glint = b.glint;
        this.states = Collections.unmodifiableMap(new LinkedHashMap<>(b.states));
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        Builder b = new Builder();
        b.extendsKind = extendsKind;
        b.fill = fill;
        b.pattern = pattern;
        b.tint = tint;
        b.border = border;
        b.borderWidth = borderWidth;
        b.innerBorder = innerBorder;
        b.bevelLight = bevelLight;
        b.bevelDark = bevelDark;
        b.highlight = highlight;
        b.lowlight = lowlight;
        b.radius = radius;
        b.corners = corners;
        b.round = round;
        b.shadow = shadow;
        b.ring = ring;
        b.ringWidth = ringWidth;
        b.ringOffset = ringOffset;
        b.offsetX = offsetX;
        b.offsetY = offsetY;
        b.opacity = opacity;
        b.text = text;
        b.textShadow = textShadow;
        b.sprite = sprite;
        b.glint = glint;
        b.states.putAll(states);
        return b;
    }

    @Nullable
    public String extendsKind() {
        return extendsKind;
    }

    public Map<String, SurfaceStyle> states() {
        return states;
    }

    public SurfaceStyle withoutExtends() {
        if (extendsKind == null) return this;
        Builder b = toBuilder();
        b.extendsKind = null;
        return b.build();
    }

    public SurfaceStyle merge(@Nullable SurfaceStyle over) {
        if (over == null || over == EMPTY) return this;
        if (this == EMPTY) return over;
        Builder b = toBuilder();
        if (over.extendsKind != null) b.extendsKind = over.extendsKind;
        if (over.fill != null) b.fill = over.fill;
        if (over.pattern != null) b.pattern = over.pattern;
        if (over.tint != null) b.tint = over.tint;
        if (over.border != null) b.border = over.border;
        if (over.borderWidth != null) b.borderWidth = over.borderWidth;
        if (over.innerBorder != null) b.innerBorder = over.innerBorder;
        if (over.bevelLight != null) b.bevelLight = over.bevelLight;
        if (over.bevelDark != null) b.bevelDark = over.bevelDark;
        if (over.highlight != null) b.highlight = over.highlight;
        if (over.lowlight != null) b.lowlight = over.lowlight;
        if (over.radius != null) b.radius = over.radius;
        if (over.corners != null) b.corners = over.corners;
        if (over.round != null) b.round = over.round;
        if (over.shadow != null) b.shadow = over.shadow;
        if (over.ring != null) b.ring = over.ring;
        if (over.ringWidth != null) b.ringWidth = over.ringWidth;
        if (over.ringOffset != null) b.ringOffset = over.ringOffset;
        if (over.offsetX != null) b.offsetX = over.offsetX;
        if (over.offsetY != null) b.offsetY = over.offsetY;
        if (over.opacity != null) b.opacity = over.opacity;
        if (over.text != null) b.text = over.text;
        if (over.textShadow != null) b.textShadow = over.textShadow;
        if (over.sprite != null) b.sprite = over.sprite;
        if (over.glint != null) b.glint = over.glint;
        for (Map.Entry<String, SurfaceStyle> entry : over.states.entrySet()) {
            SurfaceStyle existing = b.states.get(entry.getKey());
            b.states.put(entry.getKey(), existing == null ? entry.getValue() : existing.merge(entry.getValue()));
        }
        return b.build();
    }

    public SurfaceStyle flatten(int flags) {
        int index = flags & (SurfaceState.COUNT - 1);
        SurfaceStyle cached = flattened[index];
        if (cached != null) return cached;
        Builder b = toBuilder();
        b.states.clear();
        SurfaceStyle result = b.build();
        for (int flag : SurfaceState.ORDER) {
            if ((flags & flag) == 0) continue;
            SurfaceStyle state = states.get(SurfaceState.name(flag));
            if (state != null) result = result.merge(state.withoutStates());
        }
        flattened[index] = result;
        return result;
    }

    private SurfaceStyle withoutStates() {
        if (states.isEmpty()) return this;
        Builder b = toBuilder();
        b.states.clear();
        return b.build();
    }

    public Resolved resolve(Theme theme, int flags) {
        SurfaceStyle s = flatten(flags);
        CornerMode mode = s.corners != null ? s.corners : CornerMode.SQUARE;
        CornerMode override = theme.cornerOverride();
        if (override != null && mode != CornerMode.SQUARE) mode = override;
        int r = mode == CornerMode.SQUARE ? 0 : theme.radius(s.radius);
        Corners c = Corners.of(r, s.round != null ? s.round : Corners.ALL);
        ShadowSpec shadowSpec = s.shadow != null ? s.shadow : ShadowSpec.NONE;
        return new Resolved(
                s.fill != null ? s.fill.resolve(theme) : null,
                s.pattern != null ? s.pattern.resolve(theme) : null,
                ColorRef.resolve(theme, s.tint),
                ColorRef.resolve(theme, s.border),
                s.borderWidth != null ? Math.max(0, s.borderWidth) : (ColorRef.isNone(s.border) ? 0 : 1),
                ColorRef.resolve(theme, s.innerBorder),
                ColorRef.resolve(theme, s.bevelLight),
                ColorRef.resolve(theme, s.bevelDark),
                ColorRef.resolve(theme, s.highlight),
                ColorRef.resolve(theme, s.lowlight),
                c, mode,
                shadowSpec.isNone() ? null : shadowSpec,
                shadowSpec.isNone() ? 0 : ColorRef.resolve(theme, shadowSpec.color()),
                ColorRef.resolve(theme, s.ring),
                s.ringWidth != null ? s.ringWidth : 1,
                s.ringOffset != null ? s.ringOffset : 0,
                s.offsetX != null ? s.offsetX : 0,
                s.offsetY != null ? s.offsetY : 0,
                s.opacity != null ? s.opacity : 1f,
                s.text != null && !ColorRef.isNone(s.text),
                ColorRef.resolve(theme, s.text),
                s.textShadow,
                s.sprite,
                s.glint != null && s.glint);
    }

    public record Resolved(@Nullable Paint fill, @Nullable Paint pattern, int tint, int border, int borderWidth, int innerBorder,
                           int bevelLight, int bevelDark, int highlight, int lowlight, Corners corners, CornerMode mode,
                           @Nullable ShadowSpec shadow, int shadowColor, int ring, int ringWidth, int ringOffset,
                           int offsetX, int offsetY, float opacity, boolean hasText, int text, @Nullable Boolean textShadow,
                           @Nullable ResourceLocation sprite, boolean glint) {
        public int radius() {
            return corners.max();
        }

        public int textOr(int fallback) {
            return hasText ? text : fallback;
        }

        public int contentInset() {
            return borderWidth + (innerBorder != 0 ? 1 : 0);
        }

        public Resolved withCornerMask(int mask) {
            if (mask == Corners.ALL) return this;
            Corners masked = new Corners((mask & Corners.TOP_LEFT) != 0 ? corners.topLeft() : 0,
                    (mask & Corners.TOP_RIGHT) != 0 ? corners.topRight() : 0,
                    (mask & Corners.BOTTOM_RIGHT) != 0 ? corners.bottomRight() : 0,
                    (mask & Corners.BOTTOM_LEFT) != 0 ? corners.bottomLeft() : 0);
            return new Resolved(fill, pattern, tint, border, borderWidth, innerBorder, bevelLight, bevelDark, highlight, lowlight,
                    masked, mode, shadow, shadowColor, ring, ringWidth, ringOffset, offsetX, offsetY, opacity, hasText, text,
                    textShadow, sprite, glint);
        }
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        if (extendsKind != null) json.addProperty("extends", extendsKind);
        if (fill != null) json.add("fill", fill.toJson());
        if (pattern != null) json.add("pattern", pattern.toJson());
        put(json, "tint", tint);
        put(json, "border", border);
        if (borderWidth != null) json.addProperty("border_width", borderWidth);
        put(json, "inner_border", innerBorder);
        put(json, "bevel_light", bevelLight);
        put(json, "bevel_dark", bevelDark);
        put(json, "highlight", highlight);
        put(json, "lowlight", lowlight);
        if (radius != null) {
            if (radius.chars().allMatch(Character::isDigit)) json.addProperty("radius", Integer.parseInt(radius));
            else json.addProperty("radius", radius);
        }
        if (corners != null) json.addProperty("corners", corners.id());
        if (round != null) json.addProperty("round", Corners.maskName(round));
        if (shadow != null) json.add("shadow", shadow.toJson());
        put(json, "ring", ring);
        if (ringWidth != null) json.addProperty("ring_width", ringWidth);
        if (ringOffset != null) json.addProperty("ring_offset", ringOffset);
        if (offsetX != null) json.addProperty("offset_x", offsetX);
        if (offsetY != null) json.addProperty("offset_y", offsetY);
        if (opacity != null) json.addProperty("opacity", opacity);
        put(json, "text", text);
        if (textShadow != null) json.addProperty("text_shadow", textShadow);
        if (sprite != null) json.addProperty("sprite", sprite.toString());
        if (glint != null) json.addProperty("glint", glint);
        states.forEach((key, value) -> json.add(key, value.toJson()));
        return json;
    }

    private static void put(JsonObject json, String key, @Nullable String value) {
        if (value != null) json.addProperty(key, value);
    }

    public static SurfaceStyle fromJson(JsonObject json) {
        Builder b = builder();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String key = entry.getKey();
            JsonElement value = entry.getValue();
            int stateFlag = SurfaceState.flag(key);
            if (stateFlag != 0 && value.isJsonObject()) {
                b.state(SurfaceState.name(stateFlag), fromJson(value.getAsJsonObject()));
                continue;
            }
            if (value.isJsonNull()) continue;
            switch (key) {
                case "extends" -> b.extendsKind = value.getAsString();
                case "fill" -> b.fill = PaintSpec.fromJson(value);
                case "pattern" -> b.pattern = PaintSpec.fromJson(value);
                case "tint" -> b.tint = value.getAsString();
                case "border" -> {
                    if (value.isJsonObject()) {
                        JsonObject border = value.getAsJsonObject();
                        if (border.has("color")) b.border = border.get("color").getAsString();
                        if (border.has("width")) b.borderWidth = border.get("width").getAsInt();
                    } else {
                        b.border = value.getAsString();
                    }
                }
                case "border_width" -> b.borderWidth = value.getAsInt();
                case "inner_border" -> b.innerBorder = value.getAsString();
                case "bevel_light" -> b.bevelLight = value.getAsString();
                case "bevel_dark" -> b.bevelDark = value.getAsString();
                case "highlight" -> b.highlight = value.getAsString();
                case "lowlight" -> b.lowlight = value.getAsString();
                case "radius" -> b.radius = value.getAsString();
                case "corners" -> b.corners = CornerMode.parse(value.getAsString(), CornerMode.SQUARE);
                case "round" -> b.round = Corners.parseMask(value.getAsString());
                case "shadow" -> b.shadow = ShadowSpec.fromJson(value);
                case "ring" -> b.ring = value.getAsString();
                case "ring_width" -> b.ringWidth = value.getAsInt();
                case "ring_offset" -> b.ringOffset = value.getAsInt();
                case "offset_x" -> b.offsetX = value.getAsInt();
                case "offset_y" -> b.offsetY = value.getAsInt();
                case "opacity" -> b.opacity = value.getAsFloat();
                case "text" -> b.text = value.getAsString();
                case "text_shadow" -> b.textShadow = value.getAsBoolean();
                case "sprite" -> b.sprite = ResourceLocation.parse(value.getAsString());
                case "glint" -> b.glint = value.getAsBoolean();
                default -> {
                }
            }
        }
        return b.build();
    }

    public static final class Builder {
        @Nullable String extendsKind;
        @Nullable PaintSpec fill;
        @Nullable PaintSpec pattern;
        @Nullable String tint;
        @Nullable String border;
        @Nullable Integer borderWidth;
        @Nullable String innerBorder;
        @Nullable String bevelLight;
        @Nullable String bevelDark;
        @Nullable String highlight;
        @Nullable String lowlight;
        @Nullable String radius;
        @Nullable CornerMode corners;
        @Nullable Integer round;
        @Nullable ShadowSpec shadow;
        @Nullable String ring;
        @Nullable Integer ringWidth;
        @Nullable Integer ringOffset;
        @Nullable Integer offsetX;
        @Nullable Integer offsetY;
        @Nullable Float opacity;
        @Nullable String text;
        @Nullable Boolean textShadow;
        @Nullable ResourceLocation sprite;
        @Nullable Boolean glint;
        final Map<String, SurfaceStyle> states = new LinkedHashMap<>();

        private Builder() {
        }

        public Builder extend(String kind) {
            this.extendsKind = kind;
            return this;
        }

        public Builder fill(String ref) {
            this.fill = PaintSpec.color(ref);
            return this;
        }

        public Builder fill(PaintSpec paint) {
            this.fill = paint;
            return this;
        }

        public Builder pattern(@Nullable PaintSpec paint) {
            this.pattern = paint;
            return this;
        }

        public Builder tint(String ref) {
            this.tint = ref;
            return this;
        }

        public Builder border(String ref) {
            this.border = ref;
            return this;
        }

        public Builder border(String ref, int width) {
            this.border = ref;
            this.borderWidth = width;
            return this;
        }

        public Builder borderWidth(int width) {
            this.borderWidth = width;
            return this;
        }

        public Builder innerBorder(String ref) {
            this.innerBorder = ref;
            return this;
        }

        public Builder bevel(String light, String dark) {
            this.bevelLight = light;
            this.bevelDark = dark;
            return this;
        }

        public Builder highlight(String ref) {
            this.highlight = ref;
            return this;
        }

        public Builder lowlight(String ref) {
            this.lowlight = ref;
            return this;
        }

        public Builder radius(String ref) {
            this.radius = ref;
            return this;
        }

        public Builder radius(int px) {
            this.radius = Integer.toString(px);
            return this;
        }

        public Builder corners(CornerMode mode) {
            this.corners = mode;
            return this;
        }

        public Builder rounded(String radius, CornerMode mode) {
            this.radius = radius;
            this.corners = mode;
            return this;
        }

        public Builder round(int mask) {
            this.round = mask;
            return this;
        }

        public Builder shadow(ShadowSpec shadow) {
            this.shadow = shadow;
            return this;
        }

        public Builder ring(String ref, int width, int offset) {
            this.ring = ref;
            this.ringWidth = width;
            this.ringOffset = offset;
            return this;
        }

        public Builder ring(String ref) {
            this.ring = ref;
            return this;
        }

        public Builder offset(int x, int y) {
            this.offsetX = x;
            this.offsetY = y;
            return this;
        }

        public Builder opacity(float opacity) {
            this.opacity = opacity;
            return this;
        }

        public Builder text(String ref) {
            this.text = ref;
            return this;
        }

        public Builder textShadow(boolean shadow) {
            this.textShadow = shadow;
            return this;
        }

        public Builder sprite(ResourceLocation sprite) {
            this.sprite = sprite;
            return this;
        }

        public Builder glint(boolean glint) {
            this.glint = glint;
            return this;
        }

        public Builder state(String name, SurfaceStyle style) {
            SurfaceStyle existing = states.get(name);
            states.put(name, existing == null ? style : existing.merge(style));
            return this;
        }

        public Builder state(int flag, Builder style) {
            return state(SurfaceState.name(flag), style.build());
        }

        public Builder hover(Builder style) {
            return state(SurfaceState.HOVER, style);
        }

        public Builder pressed(Builder style) {
            return state(SurfaceState.PRESSED, style);
        }

        public Builder focused(Builder style) {
            return state(SurfaceState.FOCUSED, style);
        }

        public Builder disabled(Builder style) {
            return state(SurfaceState.DISABLED, style);
        }

        public Builder selected(Builder style) {
            return state(SurfaceState.SELECTED, style);
        }

        public SurfaceStyle build() {
            return new SurfaceStyle(this);
        }
    }
}
