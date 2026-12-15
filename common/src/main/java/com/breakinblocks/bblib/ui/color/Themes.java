package com.breakinblocks.bblib.ui.color;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.ui.style.CornerMode;
import com.breakinblocks.bblib.ui.style.PaintSpec;
import com.breakinblocks.bblib.ui.style.ShadowSpec;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceStyle;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class Themes {
    private static final Map<ResourceLocation, Theme> CODE = new LinkedHashMap<>();
    private static final Map<ResourceLocation, JsonObject> RESOURCE_JSON = new LinkedHashMap<>();
    private static final Map<ResourceLocation, JsonObject> CONFIG_JSON = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Theme> RESOLVED = new LinkedHashMap<>();
    private static final List<Consumer<Theme>> LISTENERS = new ArrayList<>();

    public static final ResourceLocation DARK_ID = BBLib.id("dark");
    public static final ResourceLocation MIDNIGHT_ID = BBLib.id("midnight");
    public static final ResourceLocation BLOOD_ID = BBLib.id("blood");
    public static final ResourceLocation VANILLA_ID = BBLib.id("vanilla");
    public static final ResourceLocation SOFT_ID = BBLib.id("soft");
    public static final ResourceLocation SOFT_LIGHT_ID = BBLib.id("soft_light");
    public static final ResourceLocation SOFT_HD_ID = BBLib.id("soft_hd");
    public static final ResourceLocation BRUTAL_ID = BBLib.id("brutal");
    public static final ResourceLocation GLASS_ID = BBLib.id("glass");
    public static final ResourceLocation PARCHMENT_ID = BBLib.id("parchment");
    public static final ResourceLocation DEEPSLATE_ID = BBLib.id("deepslate");
    public static final ResourceLocation OAK_ID = BBLib.id("oak");
    public static final ResourceLocation OBSIDIAN_ID = BBLib.id("obsidian");

    public static final Theme DARK = Theme.builder(DARK_ID)
            .style(Theme.Style.FLAT)
            .color(ColorToken.WINDOW_BG, 0xFF16191C)
            .color(ColorToken.PANEL_BG, 0xFF1B1F23)
            .color(ColorToken.INSET_BG, 0xFF0E1113)
            .color(ColorToken.HEADER_BG, 0xFF12403C)
            .color(ColorToken.BORDER_OUT, 0xFF9BA3A9)
            .color(ColorToken.BORDER_IN, 0xFF000000)
            .color(ColorToken.BORDER_SOFT, 0xFF454C52)
            .color(ColorToken.TEXT, 0xFFE4E9EC)
            .color(ColorToken.TEXT_DIM, 0xFF8C969C)
            .color(ColorToken.TEXT_TITLE, 0xFFE4E9EC)
            .color(ColorToken.TEXT_DISABLED, 0xFF5C666C)
            .color(ColorToken.ACCENT, 0xFF35F1D7)
            .color(ColorToken.ACCENT_DIM, 0xFF17544B)
            .color(ColorToken.POSITIVE, 0xFF58E07E)
            .color(ColorToken.WARNING, 0xFFE0B458)
            .color(ColorToken.NEGATIVE, 0xFFE05858)
            .color(ColorToken.HOVER, 0x2AFFFFFF)
            .color(ColorToken.SELECTED, 0x6017544B)
            .color(ColorToken.FOCUS, 0xFF35F1D7)
            .color(ColorToken.BUTTON_BG, 0xFF1B1F23)
            .color(ColorToken.BUTTON_HOVER, 0xFF12403C)
            .color(ColorToken.BUTTON_DISABLED, 0xFF0E1113)
            .color(ColorToken.SCROLL_TRACK, 0x40FFFFFF)
            .color(ColorToken.SCROLL_THUMB, 0xFF8C969C)
            .color(ColorToken.SLOT_BG, 0xFF0E1113)
            .color(ColorToken.SLOT_BORDER, 0xFF454C52)
            .color(ColorToken.TOOLTIP_BG, 0xF0100010)
            .color(ColorToken.TOOLTIP_BORDER, 0xFF17544B)
            .color(ColorToken.OVERLAY_DIM, 0xA0000000)
            .color(ColorToken.PROGRESS_BG, 0xFF0E1113)
            .color(ColorToken.PROGRESS_FILL, 0xFF17544B)
            .color(ColorToken.PROGRESS_EDGE, 0xFF35F1D7)
            .color(ColorToken.GRAPH_LINE, 0xFF35F1D7)
            .color(ColorToken.GRAPH_FILL, 0xFF17544B)
            .color(ColorToken.TITLE_BAR, 0xFF0E1113)
            .color(ColorToken.TITLE_BAR_ACTIVE, 0xFF12403C)
            .color(ColorToken.RESIZE_GRIP, 0xFF454C52)
            .metric(Theme.BORDER, 1)
            .metric(Theme.HEADER_HEIGHT, 11)
            .metric(Theme.TITLE_BAR_HEIGHT, 12)
            .metric(Theme.PADDING, 4)
            .metric(Theme.GAP, 2)
            .metric(Theme.ROW_HEIGHT, 12)
            .metric(Theme.BUTTON_HEIGHT, 14)
            .metric(Theme.SCROLLBAR_WIDTH, 4)
            .metric(Theme.SLOT_SIZE, 18)
            .metric(Theme.RESIZE_GRIP_SIZE, 6)
            .flag(Theme.TEXT_SHADOW, false)
            .flag(Theme.UPPERCASE_HEADERS, true)
            .build();

    public static final Theme MIDNIGHT = DARK.derive(MIDNIGHT_ID)
            .color(ColorToken.WINDOW_BG, 0xFF1B1B26)
            .color(ColorToken.PANEL_BG, 0xFF1B1B26)
            .color(ColorToken.INSET_BG, 0xFF10101A)
            .color(ColorToken.HEADER_BG, 0xFF262638)
            .color(ColorToken.BORDER_OUT, 0xFF3C3C58)
            .color(ColorToken.BORDER_IN, 0xFF3C3C58)
            .color(ColorToken.BORDER_SOFT, 0xFF3C3C58)
            .color(ColorToken.TEXT, 0xFFE8E8F2)
            .color(ColorToken.TEXT_DIM, 0xFF9A9AB4)
            .color(ColorToken.TEXT_TITLE, 0xFFF2E9C9)
            .color(ColorToken.TEXT_DISABLED, 0xFF5A5A74)
            .color(ColorToken.ACCENT, 0xFF6FD7E8)
            .color(ColorToken.ACCENT_DIM, 0xFF2C5A66)
            .color(ColorToken.POSITIVE, 0xFF7FD46B)
            .color(ColorToken.WARNING, 0xFFF5C542)
            .color(ColorToken.NEGATIVE, 0xFFE0556A)
            .color(ColorToken.FOCUS, 0xFF6FD7E8)
            .color(ColorToken.BUTTON_BG, 0xFF262638)
            .color(ColorToken.BUTTON_HOVER, 0xFF34344C)
            .color(ColorToken.BUTTON_DISABLED, 0xFF10101A)
            .color(ColorToken.SCROLL_THUMB, 0xFF6FD7E8)
            .color(ColorToken.SLOT_BG, 0xFF10101A)
            .color(ColorToken.SLOT_BORDER, 0xFF3C3C58)
            .color(ColorToken.TOOLTIP_BORDER, 0xFF3C3C58)
            .color(ColorToken.OVERLAY_DIM, 0xE0101018)
            .color(ColorToken.PROGRESS_BG, 0xFF10101A)
            .color(ColorToken.PROGRESS_FILL, 0xFF2C5A66)
            .color(ColorToken.PROGRESS_EDGE, 0xFF6FD7E8)
            .color(ColorToken.GRAPH_LINE, 0xFF6FD7E8)
            .color(ColorToken.GRAPH_FILL, 0xFF2C5A66)
            .color(ColorToken.TITLE_BAR, 0xFF10101A)
            .color(ColorToken.TITLE_BAR_ACTIVE, 0xFF262638)
            .flag(Theme.UPPERCASE_HEADERS, false)
            .flag(Theme.TEXT_SHADOW, true)
            .build();

    public static final Theme BLOOD = DARK.derive(BLOOD_ID)
            .opacity(1f)
            .color(ColorToken.WINDOW_BG, 0xCC2A1520)
            .color(ColorToken.PANEL_BG, 0xCC1A0A0A)
            .color(ColorToken.INSET_BG, 0xCC120606)
            .color(ColorToken.HEADER_BG, 0xFF4A1A2A)
            .color(ColorToken.BORDER_OUT, 0xFF6B1A1A)
            .color(ColorToken.BORDER_IN, 0xFF1A0A0A)
            .color(ColorToken.BORDER_SOFT, 0xFF6B1A1A)
            .color(ColorToken.TEXT, 0xFFCFCFCF)
            .color(ColorToken.TEXT_DIM, 0xFF8A7A7A)
            .color(ColorToken.TEXT_TITLE, 0xFFA05050)
            .color(ColorToken.TEXT_DISABLED, 0xFF5A4444)
            .color(ColorToken.ACCENT, 0xFFE7B0C0)
            .color(ColorToken.ACCENT_DIM, 0xFF8B3A3A)
            .color(ColorToken.HOVER, 0x44FFFFFF)
            .color(ColorToken.SELECTED, 0xAA4A1A2A)
            .color(ColorToken.FOCUS, 0xFFE7B0C0)
            .color(ColorToken.BUTTON_BG, 0xCC2A1520)
            .color(ColorToken.BUTTON_HOVER, 0xFF4A1A2A)
            .color(ColorToken.BUTTON_DISABLED, 0xCC120606)
            .color(ColorToken.SCROLL_TRACK, 0x40FFFFFF)
            .color(ColorToken.SCROLL_THUMB, 0xFF8B3A3A)
            .color(ColorToken.SLOT_BG, 0xCC120606)
            .color(ColorToken.SLOT_BORDER, 0xFF6B1A1A)
            .color(ColorToken.TOOLTIP_BORDER, 0xFF6B1A1A)
            .color(ColorToken.PROGRESS_BG, 0xCC120606)
            .color(ColorToken.PROGRESS_FILL, 0xFF8B3A3A)
            .color(ColorToken.PROGRESS_EDGE, 0xFFE7B0C0)
            .color(ColorToken.GRAPH_LINE, 0xFFE7B0C0)
            .color(ColorToken.GRAPH_FILL, 0xFF8B3A3A)
            .color(ColorToken.TITLE_BAR, 0xCC1A0A0A)
            .color(ColorToken.TITLE_BAR_ACTIVE, 0xFF4A1A2A)
            .color(ColorToken.RESIZE_GRIP, 0xFF6B1A1A)
            .flag(Theme.UPPERCASE_HEADERS, false)
            .build();

    public static final Theme VANILLA = Theme.builder(VANILLA_ID)
            .style(Theme.Style.BEVEL)
            .color(ColorToken.WINDOW_BG, 0xFFC6C6C6)
            .color(ColorToken.PANEL_BG, 0xFFC6C6C6)
            .color(ColorToken.INSET_BG, 0xFF8B8B8B)
            .color(ColorToken.HEADER_BG, 0xFFA0A0A0)
            .color(ColorToken.BORDER_OUT, 0xFF000000)
            .color(ColorToken.BORDER_IN, 0xFFFFFFFF)
            .color(ColorToken.BORDER_SOFT, 0xFF555555)
            .color(ColorToken.TEXT, 0xFF404040)
            .color(ColorToken.TEXT_DIM, 0xFF808080)
            .color(ColorToken.TEXT_TITLE, 0xFF404040)
            .color(ColorToken.TEXT_DISABLED, 0xFFA0A0A0)
            .color(ColorToken.ACCENT, 0xFF3F76E4)
            .color(ColorToken.ACCENT_DIM, 0xFF7A9AD6)
            .color(ColorToken.POSITIVE, 0xFF2E7D32)
            .color(ColorToken.WARNING, 0xFFB8860B)
            .color(ColorToken.NEGATIVE, 0xFFB22222)
            .color(ColorToken.HOVER, 0x80FFFFFF)
            .color(ColorToken.SELECTED, 0x803F76E4)
            .color(ColorToken.FOCUS, 0xFFFFFFFF)
            .color(ColorToken.BUTTON_BG, 0xFF6F6F6F)
            .color(ColorToken.BUTTON_HOVER, 0xFF7F8FBF)
            .color(ColorToken.BUTTON_DISABLED, 0xFF4F4F4F)
            .color(ColorToken.SCROLL_TRACK, 0xFF000000)
            .color(ColorToken.SCROLL_THUMB, 0xFF808080)
            .color(ColorToken.SLOT_BG, 0xFF8B8B8B)
            .color(ColorToken.SLOT_BORDER, 0xFF373737)
            .color(ColorToken.TOOLTIP_BG, 0xF0100010)
            .color(ColorToken.TOOLTIP_BORDER, 0xFF5000FF)
            .color(ColorToken.OVERLAY_DIM, 0xC0101010)
            .color(ColorToken.PROGRESS_BG, 0xFF8B8B8B)
            .color(ColorToken.PROGRESS_FILL, 0xFF3F76E4)
            .color(ColorToken.PROGRESS_EDGE, 0xFFFFFFFF)
            .color(ColorToken.GRAPH_LINE, 0xFF3F76E4)
            .color(ColorToken.GRAPH_FILL, 0xFF7A9AD6)
            .color(ColorToken.TITLE_BAR, 0xFFC6C6C6)
            .color(ColorToken.TITLE_BAR_ACTIVE, 0xFFA0A0A0)
            .color(ColorToken.RESIZE_GRIP, 0xFF555555)
            .metric(Theme.BORDER, 1)
            .metric(Theme.HEADER_HEIGHT, 12)
            .metric(Theme.TITLE_BAR_HEIGHT, 14)
            .metric(Theme.PADDING, 6)
            .metric(Theme.GAP, 4)
            .metric(Theme.ROW_HEIGHT, 12)
            .metric(Theme.BUTTON_HEIGHT, 20)
            .metric(Theme.SCROLLBAR_WIDTH, 6)
            .metric(Theme.SLOT_SIZE, 18)
            .metric(Theme.RESIZE_GRIP_SIZE, 6)
            .flag(Theme.TEXT_SHADOW, false)
            .flag(Theme.UPPERCASE_HEADERS, false)
            .skin(Skin.vanilla())
            .build();

    public static final Theme SOFT = ThemeSeed.of(0xFF18181B, 0xFFF4F4F5, 0xFF2DD4BF).style(Theme.Style.SOFT).radius(3)
            .apply(Theme.builder(SOFT_ID))
            .color(ColorToken.HEADER_BG, 0xFF202024)
            .color(ColorToken.TITLE_BAR, 0xFF1C1C1F)
            .color(ColorToken.TITLE_BAR_ACTIVE, 0xFF222226)
            .color(ColorToken.PRIMARY_FG, 0xFF042F2E)
            .metric(Theme.TITLE_BAR_HEIGHT, 14)
            .metric(Theme.BUTTON_HEIGHT, 14)
            .metric(Theme.SCROLLBAR_WIDTH, 4)
            .flag(Theme.UPPERCASE_HEADERS, false)
            .build();

    public static final Theme SOFT_LIGHT = ThemeSeed.of(0xFFF4F4F5, 0xFF18181B, 0xFF0D9488).style(Theme.Style.SOFT).radius(3)
            .apply(Theme.builder(SOFT_LIGHT_ID))
            .color(ColorToken.WINDOW_BG, 0xFFFAFAFA)
            .color(ColorToken.CARD, 0xFFFFFFFF)
            .color(ColorToken.PANEL_BG, 0xFFFFFFFF)
            .color(ColorToken.INSET_BG, 0xFFF0F0F2)
            .color(ColorToken.HEADER_BG, 0xFFF0F0F2)
            .color(ColorToken.TITLE_BAR, 0xFFF4F4F5)
            .color(ColorToken.TITLE_BAR_ACTIVE, 0xFFEDEDEF)
            .color(ColorToken.BUTTON_BG, 0xFFFFFFFF)
            .color(ColorToken.BUTTON_HOVER, 0xFFF0F0F2)
            .color(ColorToken.SECONDARY, 0xFFF0F0F2)
            .color(ColorToken.SLOT_BG, 0xFFE4E4E7)
            .color(ColorToken.TOOLTIP_BORDER, 0xFF0D9488)
            .metric(Theme.TITLE_BAR_HEIGHT, 14)
            .flag(Theme.UPPERCASE_HEADERS, false)
            .build();

    public static final Theme SOFT_HD = SOFT.derive(SOFT_HD_ID)
            .metric(Theme.CORNER_MODE, CornerMode.SMOOTH.ordinal())
            .metric(Theme.RADIUS, 4)
            .build();

    public static final Theme BRUTAL = ThemeSeed.of(0xFFFFF4D6, 0xFF111111, 0xFFFFC933).style(Theme.Style.BRUTAL).radius(2)
            .apply(Theme.builder(BRUTAL_ID))
            .color(ColorToken.BORDER_OUT, 0xFF111111)
            .color(ColorToken.BORDER_IN, 0xFF111111)
            .color(ColorToken.BORDER_SOFT, 0xFF111111)
            .color(ColorToken.BORDER, 0xFF111111)
            .color(ColorToken.SHADOW, 0xFF111111)
            .color(ColorToken.WINDOW_BG, 0xFFFFF4D6)
            .color(ColorToken.PANEL_BG, 0xFFFFFBEE)
            .color(ColorToken.CARD, 0xFFFFFFFF)
            .color(ColorToken.INSET_BG, 0xFFFFFFFF)
            .color(ColorToken.BUTTON_BG, 0xFFFFFFFF)
            .color(ColorToken.BUTTON_HOVER, 0xFFFFE27A)
            .color(ColorToken.SECONDARY, 0xFF9FE6FF)
            .color(ColorToken.HEADER_BG, 0xFFFFC933)
            .color(ColorToken.TITLE_BAR, 0xFFFFC933)
            .color(ColorToken.TITLE_BAR_ACTIVE, 0xFFFF8FB1)
            .color(ColorToken.TEXT_TITLE, 0xFF111111)
            .color(ColorToken.PRIMARY_FG, 0xFF111111)
            .color(ColorToken.ACCENT, 0xFFE8336B)
            .color(ColorToken.FOCUS, 0xFFE8336B)
            .color(ColorToken.RING, 0xFFE8336B)
            .color(ColorToken.PROGRESS_FILL, 0xFF35C46A)
            .color(ColorToken.SLOT_BG, 0xFFFFFFFF)
            .color(ColorToken.HIGHLIGHT, 0x00000000)
            .metric(Theme.TITLE_BAR_HEIGHT, 14)
            .metric(Theme.BUTTON_HEIGHT, 16)
            .flag(Theme.UPPERCASE_HEADERS, true)
            .build();

    public static final Theme GLASS = ThemeSeed.of(0xA0121620, 0xFFF0F4F8, 0xFF7DD3FC).style(Theme.Style.GLASS).radius(3)
            .apply(Theme.builder(GLASS_ID))
            .color(ColorToken.PANEL_BG, 0x30FFFFFF)
            .color(ColorToken.CARD, 0x26FFFFFF)
            .color(ColorToken.INSET_BG, 0x50000000)
            .color(ColorToken.HEADER_BG, 0x26FFFFFF)
            .color(ColorToken.TITLE_BAR, 0x18FFFFFF)
            .color(ColorToken.TITLE_BAR_ACTIVE, 0x26FFFFFF)
            .color(ColorToken.BUTTON_BG, 0x26FFFFFF)
            .color(ColorToken.BUTTON_HOVER, 0x44FFFFFF)
            .color(ColorToken.BUTTON_DISABLED, 0x10FFFFFF)
            .color(ColorToken.SECONDARY, 0x26FFFFFF)
            .color(ColorToken.POPOVER, 0xE6182030)
            .color(ColorToken.SLOT_BG, 0x40000000)
            .color(ColorToken.SLOT_BORDER, 0x30FFFFFF)
            .color(ColorToken.MUTED, 0x30000000)
            .color(ColorToken.OVERLAY_DIM, 0x60000000)
            .metric(Theme.TITLE_BAR_HEIGHT, 14)
            .flag(Theme.BLUR_BACKGROUND, true)
            .flag(Theme.TEXT_SHADOW, true)
            .flag(Theme.UPPERCASE_HEADERS, false)
            .build();

    public static final Theme PARCHMENT = ThemeSeed.of(0xFFEBDDB9, 0xFF3B2A1A, 0xFF9C3D1E).style(Theme.Style.SOFT).radius(2)
            .apply(Theme.builder(PARCHMENT_ID))
            .color(ColorToken.BORDER_OUT, 0xFF5A4026)
            .color(ColorToken.BORDER, 0xFF8C6E48)
            .color(ColorToken.BORDER_SOFT, 0xFF8C6E48)
            .color(ColorToken.INPUT, 0xFF8C6E48)
            .color(ColorToken.HEADER_BG, 0xFFD9C291)
            .color(ColorToken.TITLE_BAR, 0xFFD9C291)
            .color(ColorToken.TITLE_BAR_ACTIVE, 0xFFCDB27A)
            .color(ColorToken.INSET_BG, 0xFFF6ECD2)
            .color(ColorToken.BUTTON_BG, 0xFFE2CFA2)
            .color(ColorToken.BUTTON_HOVER, 0xFFD6BE87)
            .color(ColorToken.SECONDARY, 0xFFE2CFA2)
            .color(ColorToken.SLOT_BG, 0xFFD9C291)
            .color(ColorToken.SHADOW, 0x803B2A1A)
            .color(ColorToken.HIGHLIGHT, 0x60FFFFFF)
            .surface(SurfaceKind.WINDOW, SurfaceStyle.builder().corners(CornerMode.CHAMFER).border("border_out")
                    .fill(PaintSpec.dither("#FFF3E7C8", "#FFDCC594", 4)).shadow(ShadowSpec.HARD_2))
            .surface(SurfaceKind.TITLE_BAR, SurfaceStyle.builder().corners(CornerMode.CHAMFER))
            .surface(SurfaceKind.BUTTON, SurfaceStyle.builder().corners(CornerMode.CHAMFER))
            .surface(SurfaceKind.CARD, SurfaceStyle.builder().corners(CornerMode.CHAMFER).shadow(ShadowSpec.HARD))
            .surface(SurfaceKind.POPOVER, SurfaceStyle.builder().corners(CornerMode.CHAMFER).border("border_out"))
            .metric(Theme.TITLE_BAR_HEIGHT, 14)
            .flag(Theme.UPPERCASE_HEADERS, false)
            .build();

    public static final Theme DEEPSLATE = material(DEEPSLATE_ID, ThemeSeed.of(0xFF2B2B31, 0xFFE6E6EA, 0xFF8FD3FF),
            ResourceLocation.withDefaultNamespace("textures/block/deepslate.png"), "#30FFFFFF", false);
    public static final Theme OAK = material(OAK_ID, ThemeSeed.of(0xFF5E4527, 0xFFF6EBD9, 0xFFF2C14E),
            ResourceLocation.withDefaultNamespace("textures/block/oak_planks.png"), "#38FFFFFF", false);
    public static final Theme OBSIDIAN = material(OBSIDIAN_ID, ThemeSeed.of(0xFF15101F, 0xFFEDE5FF, 0xFFB07CFF),
            ResourceLocation.withDefaultNamespace("textures/block/obsidian.png"), "#48FFFFFF", true);

    private static Theme material(ResourceLocation id, ThemeSeed seed, ResourceLocation texture, String tint, boolean glint) {
        PaintSpec pattern = PaintSpec.texture(texture, 16, tint);
        Theme.Builder builder = seed.style(Theme.Style.SOFT).radius(2).apply(Theme.builder(id))
                .surface(SurfaceKind.WINDOW, SurfaceStyle.builder().pattern(pattern).corners(CornerMode.CHAMFER).shadow(ShadowSpec.HARD_2))
                .surface(SurfaceKind.CARD, SurfaceStyle.builder().pattern(pattern).corners(CornerMode.CHAMFER))
                .surface(SurfaceKind.TITLE_BAR, SurfaceStyle.builder().pattern(PaintSpec.texture(texture, 16, "#20000000")).corners(CornerMode.CHAMFER))
                .surface(SurfaceKind.BUTTON, SurfaceStyle.builder().corners(CornerMode.CHAMFER))
                .surface(SurfaceKind.POPOVER, SurfaceStyle.builder().corners(CornerMode.CHAMFER))
                .metric(Theme.TITLE_BAR_HEIGHT, 14)
                .flag(Theme.TEXT_SHADOW, true)
                .flag(Theme.UPPERCASE_HEADERS, false);
        if (glint) {
            builder.surface(SurfaceKind.BUTTON + ".primary", SurfaceStyle.builder().glint(true));
            builder.surface(SurfaceKind.PROGRESS_FILL, SurfaceStyle.builder().glint(true));
        }
        return builder.build();
    }

    private static ResourceLocation defaultId = DARK_ID;
    private static float globalOpacity = 1f;

    static {
        register(DARK);
        register(MIDNIGHT);
        register(BLOOD);
        register(VANILLA);
        register(SOFT);
        register(SOFT_LIGHT);
        register(SOFT_HD);
        register(BRUTAL);
        register(GLASS);
        register(PARCHMENT);
        register(DEEPSLATE);
        register(OAK);
        register(OBSIDIAN);
    }

    private Themes() {
    }

    public static synchronized void register(Theme theme) {
        CODE.put(theme.id(), theme);
        resolveAll();
    }

    public static synchronized Theme get(ResourceLocation id) {
        Theme theme = RESOLVED.get(id);
        if (theme == null) {
            theme = RESOLVED.get(defaultId);
        }
        return theme == null ? DARK : theme;
    }

    @Nullable
    public static synchronized Theme find(ResourceLocation id) {
        return RESOLVED.get(id);
    }

    public static synchronized Theme getDefault() {
        return get(defaultId);
    }

    public static synchronized ResourceLocation getDefaultId() {
        return defaultId;
    }

    public static synchronized void setDefault(ResourceLocation id) {
        defaultId = id;
        notifyListeners();
    }

    public static synchronized float globalOpacity() {
        return globalOpacity;
    }

    public static synchronized void setGlobalOpacity(float opacity) {
        globalOpacity = Math.max(0f, Math.min(1f, opacity));
        resolveAll();
    }

    public static synchronized List<ResourceLocation> ids() {
        return Collections.unmodifiableList(new ArrayList<>(RESOLVED.keySet()));
    }

    public static synchronized void addListener(Consumer<Theme> listener) {
        LISTENERS.add(listener);
    }

    public static synchronized void setResourceJson(Map<ResourceLocation, JsonObject> json) {
        RESOURCE_JSON.clear();
        RESOURCE_JSON.putAll(json);
        resolveAll();
    }

    public static synchronized void setConfigJson(Map<ResourceLocation, JsonObject> json) {
        CONFIG_JSON.clear();
        CONFIG_JSON.putAll(json);
        resolveAll();
    }

    private static void resolveAll() {
        RESOLVED.clear();
        Set<ResourceLocation> all = new HashSet<>(CODE.keySet());
        all.addAll(RESOURCE_JSON.keySet());
        all.addAll(CONFIG_JSON.keySet());
        for (ResourceLocation id : all) {
            resolve(id, new HashSet<>());
        }
        RESOLVED.replaceAll((id, theme) -> theme.withOpacity(theme.opacity() * globalOpacity));
        notifyListeners();
    }

    @Nullable
    private static Theme resolve(ResourceLocation id, Set<ResourceLocation> visiting) {
        Theme cached = RESOLVED.get(id);
        if (cached != null) {
            return cached;
        }
        if (!visiting.add(id)) {
            BBLib.LOGGER.warn("Theme parent cycle detected at {}", id);
            return CODE.get(id);
        }
        Theme base = CODE.get(id);
        JsonObject resource = RESOURCE_JSON.get(id);
        if (resource != null) {
            Theme parent = base;
            if (resource.has("parent")) {
                ResourceLocation parentId = ResourceLocation.parse(resource.get("parent").getAsString());
                Theme resolvedParent = resolve(parentId, visiting);
                if (resolvedParent != null) {
                    parent = resolvedParent;
                }
            }
            try {
                base = Theme.fromJson(id, resource, parent);
            } catch (Exception e) {
                BBLib.LOGGER.error("Failed to parse theme {} from resource pack", id, e);
            }
        }
        JsonObject config = CONFIG_JSON.get(id);
        if (config != null) {
            Theme parent = base;
            if (config.has("parent")) {
                ResourceLocation parentId = ResourceLocation.parse(config.get("parent").getAsString());
                Theme resolvedParent = resolve(parentId, visiting);
                if (resolvedParent != null) {
                    parent = resolvedParent;
                }
            }
            try {
                base = Theme.fromJson(id, config, parent);
            } catch (Exception e) {
                BBLib.LOGGER.error("Failed to parse theme override {} from config", id, e);
            }
        }
        if (base == null) {
            visiting.remove(id);
            return null;
        }
        RESOLVED.put(id, base);
        visiting.remove(id);
        return base;
    }

    private static void notifyListeners() {
        Theme current = get(defaultId);
        for (Consumer<Theme> listener : LISTENERS) {
            try {
                listener.accept(current);
            } catch (Exception e) {
                BBLib.LOGGER.error("Theme listener failed", e);
            }
        }
    }
}
