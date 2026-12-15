package com.breakinblocks.bblib.ui.style;

import java.util.List;

public final class SurfaceKind {
    public static final String WINDOW = "window";
    public static final String DIALOG = "dialog";
    public static final String PANEL = "panel";
    public static final String INSET = "inset";
    public static final String CARD = "card";
    public static final String POPOVER = "popover";
    public static final String SHEET = "sheet";
    public static final String TOAST = "toast";
    public static final String HEADER = "header";
    public static final String TITLE_BAR = "title_bar";
    public static final String MENU_BAR = "menu_bar";
    public static final String BUTTON = "button";
    public static final String TAB = "tab";
    public static final String TAB_INDICATOR = "tab_indicator";
    public static final String FIELD = "field";
    public static final String SLOT = "slot";
    public static final String SCROLL_TRACK = "scroll_track";
    public static final String SCROLL_THUMB = "scroll_thumb";
    public static final String SLIDER_TRACK = "slider_track";
    public static final String SLIDER_FILL = "slider_fill";
    public static final String SLIDER_HANDLE = "slider_handle";
    public static final String CHECKBOX = "checkbox";
    public static final String CHECKBOX_MARK = "checkbox_mark";
    public static final String RADIO = "radio";
    public static final String RADIO_MARK = "radio_mark";
    public static final String SWITCH_TRACK = "switch_track";
    public static final String SWITCH_THUMB = "switch_thumb";
    public static final String PROGRESS_TRACK = "progress_track";
    public static final String PROGRESS_FILL = "progress_fill";
    public static final String STAT_TRACK = "stat_track";
    public static final String HOVER_TINT = "hover_tint";
    public static final String SELECTION_TINT = "selection_tint";
    public static final String FOCUS_RING = "focus_ring";
    public static final String BADGE = "badge";
    public static final String KBD = "kbd";
    public static final String ALERT = "alert";
    public static final String SKELETON = "skeleton";
    public static final String AVATAR = "avatar";
    public static final String TABLE_HEADER = "table_header";
    public static final String TABLE_ROW = "table_row";
    public static final String TABLE_ROW_ALT = "table_row_alt";
    public static final String ACCORDION_HEADER = "accordion_header";
    public static final String STEP = "step";
    public static final String STEP_LINE = "step_line";
    public static final String COMMAND_INPUT = "command_input";

    public static final List<String> BUTTON_VARIANTS = List.of("primary", "secondary", "outline", "ghost", "destructive", "link");
    public static final List<String> BADGE_VARIANTS = List.of("primary", "secondary", "outline", "destructive", "success", "warning", "info");
    public static final List<String> ALERT_VARIANTS = List.of("info", "success", "warning", "destructive");

    private SurfaceKind() {
    }

    public static String variant(String kind, String variant) {
        if (variant == null || variant.isEmpty() || variant.equals("default")) return kind;
        return kind + "." + variant;
    }
}
