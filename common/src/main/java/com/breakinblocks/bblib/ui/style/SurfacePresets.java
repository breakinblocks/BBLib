package com.breakinblocks.bblib.ui.style;

import com.breakinblocks.bblib.ui.color.Theme;
import com.breakinblocks.bblib.ui.render.Corners;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.breakinblocks.bblib.ui.style.SurfaceKind.*;

public final class SurfacePresets {
    private static final Map<Theme.Style, Map<String, SurfaceStyle>> CACHE = new EnumMap<>(Theme.Style.class);

    private SurfacePresets() {
    }

    public static synchronized Map<String, SurfaceStyle> forStyle(Theme.Style style) {
        return CACHE.computeIfAbsent(style, SurfacePresets::build);
    }

    private static Map<String, SurfaceStyle> build(Theme.Style style) {
        Map<String, SurfaceStyle> map = new LinkedHashMap<>(flat());
        Map<String, SurfaceStyle> delta = switch (style) {
            case FLAT -> Map.of();
            case BEVEL -> bevel();
            case SOFT -> soft();
            case BRUTAL -> brutal();
            case GLASS -> glass();
        };
        delta.forEach((kind, over) -> map.merge(kind, over, SurfaceStyle::merge));
        return Collections.unmodifiableMap(map);
    }

    private static SurfaceStyle.Builder s() {
        return SurfaceStyle.builder();
    }

    private static SurfaceStyle solidVariant(String fill, String text) {
        return s().fill(fill).border(fill).text(text)
                .hover(s().fill(fill + "+15").border(fill + "+15").text(text))
                .focused(s().fill(fill + "+15").border(fill + "+15").text(text))
                .pressed(s().fill(fill + "-15").border(fill + "-15").text(text))
                .selected(s().border("foreground").text(text))
                .disabled(s().fill(fill + "/35").border(fill + "/35").text(text + "/60"))
                .build();
    }

    private static SurfaceStyle clearVariant(String border, String text) {
        return s().fill("none").border(border).text(text)
                .hover(s().fill("hover").text(text))
                .focused(s().fill("hover").text(text))
                .pressed(s().fill("selected").text(text))
                .selected(s().fill("selected").border("accent").text("accent"))
                .disabled(s().fill("none").text("text_disabled"))
                .build();
    }

    private static SurfaceStyle softBadge(String color) {
        return s().fill(color + "/25").border(color).text(color).build();
    }

    private static Map<String, SurfaceStyle> flat() {
        Map<String, SurfaceStyle> m = new LinkedHashMap<>();
        m.put(WINDOW, s().fill("window_bg").border("border_out").innerBorder("border_in").build());
        m.put(DIALOG, s().extend(WINDOW).build());
        m.put(PANEL, s().fill("panel_bg").border("border_in").build());
        m.put(INSET, s().fill("inset_bg").border("border_soft").build());
        m.put(CARD, s().fill("card").border("border").text("card_fg").build());
        m.put(POPOVER, s().fill("popover").border("border_in").text("popover_fg").build());
        m.put(SHEET, s().extend(POPOVER).build());
        m.put(TOAST, s().extend(PANEL).build());
        m.put(HEADER, s().fill("header_bg").text("text_title").build());
        m.put(TITLE_BAR, s().fill("title_bar").border("border_soft").text("text_title")
                .selected(s().fill("title_bar_active")).build());
        m.put(MENU_BAR, s().fill("header_bg").build());
        m.put(BUTTON, s().fill("button_bg").border("border_soft").text("text")
                .hover(s().fill("button_hover"))
                .focused(s().fill("button_hover"))
                .pressed(s().fill("button_hover-20"))
                .selected(s().border("accent").text("accent"))
                .disabled(s().fill("button_disabled").text("text_disabled"))
                .build());
        m.put(BUTTON + ".primary", solidVariant("primary", "primary_fg"));
        m.put(BUTTON + ".destructive", solidVariant("destructive", "destructive_fg"));
        m.put(BUTTON + ".secondary", s().fill("secondary").border("border").text("secondary_fg")
                .hover(s().fill("secondary+10").text("secondary_fg"))
                .focused(s().fill("secondary+10").text("secondary_fg"))
                .pressed(s().fill("secondary-10").text("secondary_fg"))
                .selected(s().border("accent").text("accent"))
                .disabled(s().fill("secondary/50").text("text_disabled"))
                .build());
        m.put(BUTTON + ".outline", clearVariant("border", "foreground"));
        m.put(BUTTON + ".ghost", clearVariant("none", "foreground"));
        m.put(BUTTON + ".link", s().fill("none").border("none").text("link")
                .hover(s().fill("none").text("link+25"))
                .focused(s().fill("none").text("link+25"))
                .pressed(s().fill("none").text("link-15"))
                .selected(s().border("none").text("accent"))
                .disabled(s().fill("none").text("text_disabled"))
                .build());
        m.put(TAB, s().extend(BUTTON).build());
        m.put(TAB + ".underline", s().fill("none").border("none").text("text_dim")
                .hover(s().fill("none").text("text"))
                .focused(s().fill("none").text("text"))
                .pressed(s().fill("none").text("text"))
                .selected(s().border("none").text("foreground"))
                .disabled(s().fill("none").text("text_disabled"))
                .build());
        m.put(TAB + ".pill", s().fill("none").border("none").text("text_dim")
                .hover(s().fill("hover").text("text"))
                .focused(s().fill("hover").text("text"))
                .pressed(s().fill("selected").text("text"))
                .selected(s().fill("secondary").border("none").text("secondary_fg"))
                .disabled(s().fill("none").text("text_disabled"))
                .build());
        m.put(TAB_INDICATOR, s().fill("accent").build());
        m.put(FIELD, s().fill("inset_bg").border("border_soft")
                .focused(s().border("focus"))
                .disabled(s().border("text_disabled"))
                .build());
        m.put(COMMAND_INPUT, s().extend(FIELD).build());
        m.put(SLOT, s().fill("slot_bg").border("slot_border").build());
        m.put(SCROLL_TRACK, s().fill("scroll_track").build());
        m.put(SCROLL_THUMB, s().fill("scroll_thumb").hover(s().fill("scroll_thumb+20")).build());
        m.put(SLIDER_TRACK, s().extend(INSET).build());
        m.put(SLIDER_FILL, s().fill("progress_fill").build());
        m.put(SLIDER_HANDLE, s().extend(BUTTON).build());
        m.put(CHECKBOX, s().extend(INSET).hover(s().tint("hover")).disabled(s().tint("none")).build());
        m.put(CHECKBOX_MARK, s().fill("accent").disabled(s().fill("text_disabled")).build());
        m.put(RADIO, s().extend(CHECKBOX).build());
        m.put(RADIO_MARK, s().extend(CHECKBOX_MARK).build());
        m.put(SWITCH_TRACK, s().fill("inset_bg").border("border_soft")
                .hover(s().border("border_soft+20"))
                .focused(s().border("focus"))
                .selected(s().fill("accent_dim").border("accent"))
                .disabled(s().fill("button_disabled").border("text_disabled"))
                .build());
        m.put(SWITCH_THUMB, s().fill("text_dim")
                .hover(s().fill("text"))
                .selected(s().fill("accent"))
                .disabled(s().fill("text_disabled"))
                .build());
        m.put(PROGRESS_TRACK, s().extend(INSET).build());
        m.put(PROGRESS_FILL, s().fill("progress_fill").build());
        m.put(STAT_TRACK, s().fill("inset_bg").border("border_soft").build());
        m.put(HOVER_TINT, s().fill("hover").build());
        m.put(SELECTION_TINT, s().fill("selected").build());
        m.put(FOCUS_RING, s().ring("focus", 1, 0).build());
        m.put(BADGE, s().fill("secondary").border("border").text("secondary_fg").build());
        m.put(BADGE + ".primary", s().fill("primary").border("primary").text("primary_fg").build());
        m.put(BADGE + ".secondary", s().build());
        m.put(BADGE + ".outline", s().fill("none").border("border").text("foreground").build());
        m.put(BADGE + ".destructive", s().fill("destructive").border("destructive").text("destructive_fg").build());
        m.put(BADGE + ".success", softBadge("positive"));
        m.put(BADGE + ".warning", softBadge("warning"));
        m.put(BADGE + ".info", softBadge("info"));
        m.put(KBD, s().fill("muted").border("border").lowlight("border").text("muted_fg").build());
        m.put(ALERT, s().fill("card").border("border").text("card_fg").build());
        m.put(ALERT + ".info", s().fill("info/14").border("info").build());
        m.put(ALERT + ".success", s().fill("positive/14").border("positive").build());
        m.put(ALERT + ".warning", s().fill("warning/14").border("warning").build());
        m.put(ALERT + ".destructive", s().fill("destructive/14").border("destructive").build());
        m.put(SKELETON, s().fill("skeleton").build());
        m.put(AVATAR, s().fill("muted").border("border").build());
        m.put(TABLE_HEADER, s().fill("header_bg").text("text_title").build());
        m.put(TABLE_ROW, s().fill("none").text("text")
                .hover(s().fill("hover"))
                .selected(s().fill("selected"))
                .build());
        m.put(TABLE_ROW_ALT, s().fill("muted/40").build());
        m.put(ACCORDION_HEADER, s().fill("none").border("none").text("foreground")
                .hover(s().fill("hover"))
                .focused(s().fill("hover"))
                .selected(s().text("foreground"))
                .disabled(s().text("text_disabled"))
                .build());
        m.put(STEP, s().fill("muted").border("border").text("muted_fg")
                .selected(s().fill("primary").border("primary").text("primary_fg"))
                .build());
        m.put(STEP + ".done", s().fill("accent_dim").border("accent").text("accent").build());
        m.put(STEP_LINE, s().fill("border").selected(s().fill("primary")).build());
        return m;
    }

    private static Map<String, SurfaceStyle> bevel() {
        Map<String, SurfaceStyle> m = new LinkedHashMap<>();
        m.put(WINDOW, s().innerBorder("none").bevel("border_in", "border_soft").build());
        m.put(PANEL, s().border("none").bevel("border_soft", "border_in").build());
        m.put(INSET, s().border("none").bevel("border_soft", "border_in").build());
        m.put(CARD, s().border("none").bevel("border_soft", "border_in").build());
        m.put(POPOVER, s().border("none").bevel("border_soft", "border_in").build());
        m.put(SLOT, s().border("none").bevel("slot_border", "border_in").build());
        m.put(BUTTON, s().border("border_out").bevel("border_in", "border_soft").text("#FFE0E0E0").textShadow(true)
                .hover(s().text("#FFFFFFA0"))
                .pressed(s().bevel("border_soft", "border_in"))
                .build());
        m.put(KBD, s().border("border_out").bevel("border_in", "border_soft").lowlight("none").build());
        return m;
    }

    private static Map<String, SurfaceStyle> soft() {
        Map<String, SurfaceStyle> m = new LinkedHashMap<>();
        CornerMode px = CornerMode.PIXEL;
        m.put(WINDOW, s().rounded("lg", px).border("border").innerBorder("none").shadow(ShadowSpec.MD).highlight("highlight").build());
        m.put(DIALOG, s().shadow(ShadowSpec.LG).build());
        m.put(PANEL, s().rounded("md", px).border("border").build());
        m.put(INSET, s().rounded("md", px).border("input").build());
        m.put(CARD, s().rounded("lg", px).border("border").shadow(ShadowSpec.SM).highlight("highlight").build());
        m.put(POPOVER, s().rounded("md", px).border("border").innerBorder("none").shadow(ShadowSpec.MD).build());
        m.put(TOAST, s().rounded("lg", px).border("border").shadow(ShadowSpec.MD).build());
        m.put(HEADER, s().rounded("md", px).round(Corners.TOP).build());
        m.put(TITLE_BAR, s().rounded("md", px).round(Corners.TOP).border("none").lowlight("border").build());
        m.put(BUTTON, s().rounded("md", px).border("border").highlight("highlight")
                .focused(s().ring("ring", 1, 2))
                .pressed(s().offset(0, 1).highlight("none"))
                .build());
        m.put(TAB, s().round(Corners.TOP).build());
        m.put(TAB + ".pill", s().rounded("full", px).round(Corners.ALL).highlight("none").build());
        m.put(TAB + ".underline", s().highlight("none").build());
        m.put(TAB_INDICATOR, s().rounded("full", px).build());
        m.put(BUTTON + ".link", s().highlight("none").build());
        m.put(BUTTON + ".ghost", s().highlight("none").build());
        m.put(BUTTON + ".outline", s().highlight("none").build());
        m.put(FIELD, s().rounded("md", px).border("input").focused(s().border("ring").ring("ring/40", 1, 1)).build());
        m.put(SLOT, s().rounded("sm", px).build());
        m.put(SCROLL_TRACK, s().rounded("full", px).build());
        m.put(SCROLL_THUMB, s().rounded("full", px).build());
        m.put(SLIDER_TRACK, s().rounded("full", px).build());
        m.put(SLIDER_FILL, s().rounded("full", px).build());
        m.put(SLIDER_HANDLE, s().rounded("full", px).build());
        m.put(CHECKBOX, s().rounded("sm", px).build());
        m.put(CHECKBOX_MARK, s().radius(1).corners(px).build());
        m.put(RADIO, s().rounded("full", px).build());
        m.put(RADIO_MARK, s().rounded("full", px).build());
        m.put(SWITCH_TRACK, s().rounded("full", px).build());
        m.put(SWITCH_THUMB, s().rounded("full", px).build());
        m.put(PROGRESS_TRACK, s().rounded("full", px).build());
        m.put(PROGRESS_FILL, s().rounded("full", px).build());
        m.put(STAT_TRACK, s().rounded("sm", px).build());
        m.put(HOVER_TINT, s().rounded("sm", px).build());
        m.put(SELECTION_TINT, s().rounded("sm", px).build());
        m.put(FOCUS_RING, s().rounded("md", px).ring("ring", 1, 2).build());
        m.put(BADGE, s().rounded("full", px).build());
        m.put(KBD, s().rounded("sm", px).build());
        m.put(ALERT, s().rounded("lg", px).build());
        m.put(SKELETON, s().rounded("sm", px).build());
        m.put(AVATAR, s().rounded("sm", px).build());
        m.put(ACCORDION_HEADER, s().rounded("sm", px).build());
        m.put(STEP, s().rounded("full", px).build());
        m.put(COMMAND_INPUT, s().focused(s().ring("none")).build());
        return m;
    }

    private static SurfaceStyle.Builder rounded(SurfaceStyle.Builder b) {
        return b.rounded("md", CornerMode.CHAMFER);
    }

    private static Map<String, SurfaceStyle> brutal() {
        Map<String, SurfaceStyle> m = new LinkedHashMap<>();
        m.put(WINDOW, rounded(s()).border("border_out", 2).innerBorder("none").shadow(ShadowSpec.HARD_3).build());
        m.put(DIALOG, s().shadow(ShadowSpec.HARD_3).build());
        m.put(PANEL, rounded(s()).border("border_out", 2).build());
        m.put(INSET, rounded(s()).border("border_out", 2).build());
        m.put(CARD, rounded(s()).border("border_out", 2).shadow(ShadowSpec.HARD_2).build());
        m.put(POPOVER, rounded(s()).border("border_out").shadow(ShadowSpec.HARD_2).build());
        m.put(TOAST, rounded(s()).border("border_out", 2).shadow(ShadowSpec.HARD_2).build());
        m.put(TITLE_BAR, s().border("none").lowlight("border_out").build());
        m.put(BUTTON, rounded(s()).border("border_out", 2).shadow(ShadowSpec.HARD_2)
                .hover(s().offset(-1, -1).shadow(ShadowSpec.HARD_3))
                .focused(s().ring("focus", 1, 2))
                .pressed(s().offset(2, 2).shadow(ShadowSpec.NONE))
                .disabled(s().shadow(ShadowSpec.NONE).offset(0, 0))
                .build());
        m.put(BUTTON + ".primary", s().border("border_out").hover(s().border("border_out")).focused(s().border("border_out"))
                .pressed(s().border("border_out")).build());
        m.put(BUTTON + ".destructive", s().border("border_out").hover(s().border("border_out")).focused(s().border("border_out"))
                .pressed(s().border("border_out")).build());
        m.put(BUTTON + ".ghost", s().shadow(ShadowSpec.NONE).hover(s().shadow(ShadowSpec.NONE).offset(0, 0))
                .pressed(s().offset(0, 0)).build());
        m.put(BUTTON + ".link", s().shadow(ShadowSpec.NONE).hover(s().shadow(ShadowSpec.NONE).offset(0, 0))
                .pressed(s().offset(0, 0)).build());
        m.put(TAB, s().shadow(ShadowSpec.NONE).hover(s().shadow(ShadowSpec.NONE).offset(0, 0)).pressed(s().offset(0, 0)).round(Corners.TOP).build());
        m.put(FIELD, rounded(s()).border("border_out", 2).focused(s().border("focus").shadow(ShadowSpec.HARD_2)).build());
        m.put(SWITCH_TRACK, s().border("border_out", 2).selected(s().border("border_out")).build());
        m.put(BADGE, s().radius(1).corners(CornerMode.CHAMFER).border("border_out").build());
        m.put(KBD, rounded(s()).border("border_out").lowlight("none").shadow(ShadowSpec.HARD).build());
        m.put(ALERT, rounded(s()).border("border_out", 2).shadow(ShadowSpec.HARD_2).build());
        m.put(PROGRESS_TRACK, s().border("border_out", 2).build());
        m.put(FOCUS_RING, s().ring("focus", 2, 2).build());
        m.put(STEP, s().rounded("md", CornerMode.CHAMFER).border("border_out", 2).build());
        return m;
    }

    private static Map<String, SurfaceStyle> glass() {
        Map<String, SurfaceStyle> m = new LinkedHashMap<>();
        CornerMode px = CornerMode.PIXEL;
        m.put(WINDOW, s().rounded("lg", px).border("foreground/30").innerBorder("none").highlight("foreground/20").build());
        m.put(PANEL, s().rounded("md", px).border("foreground/16").build());
        m.put(INSET, s().rounded("md", px).border("foreground/14").build());
        m.put(CARD, s().rounded("lg", px).border("foreground/22").highlight("foreground/16").build());
        m.put(POPOVER, s().rounded("md", px).border("foreground/30").innerBorder("none").shadow(ShadowSpec.SM).build());
        m.put(TOAST, s().rounded("lg", px).border("foreground/30").build());
        m.put(HEADER, s().rounded("md", px).round(Corners.TOP).build());
        m.put(TITLE_BAR, s().rounded("md", px).round(Corners.TOP).border("none").lowlight("foreground/16").build());
        m.put(BUTTON, s().rounded("md", px).border("foreground/22").highlight("foreground/14")
                .focused(s().ring("ring/70", 1, 2))
                .pressed(s().highlight("none"))
                .build());
        m.put(TAB, s().round(Corners.TOP).build());
        m.put(FIELD, s().rounded("md", px).border("foreground/22").focused(s().border("ring")).build());
        m.put(SLOT, s().rounded("sm", px).build());
        m.put(SCROLL_TRACK, s().rounded("full", px).build());
        m.put(SCROLL_THUMB, s().rounded("full", px).build());
        m.put(SLIDER_TRACK, s().rounded("full", px).build());
        m.put(SLIDER_FILL, s().rounded("full", px).build());
        m.put(SLIDER_HANDLE, s().rounded("full", px).build());
        m.put(CHECKBOX, s().rounded("sm", px).build());
        m.put(RADIO, s().rounded("full", px).build());
        m.put(RADIO_MARK, s().rounded("full", px).build());
        m.put(SWITCH_TRACK, s().rounded("full", px).build());
        m.put(SWITCH_THUMB, s().rounded("full", px).build());
        m.put(PROGRESS_TRACK, s().rounded("full", px).build());
        m.put(PROGRESS_FILL, s().rounded("full", px).build());
        m.put(HOVER_TINT, s().rounded("sm", px).build());
        m.put(SELECTION_TINT, s().rounded("sm", px).build());
        m.put(FOCUS_RING, s().rounded("md", px).ring("ring", 1, 2).build());
        m.put(BADGE, s().rounded("full", px).build());
        m.put(KBD, s().rounded("sm", px).build());
        m.put(ALERT, s().rounded("lg", px).build());
        m.put(SKELETON, s().rounded("sm", px).build());
        m.put(AVATAR, s().rounded("sm", px).build());
        m.put(STEP, s().rounded("full", px).build());
        return m;
    }
}
