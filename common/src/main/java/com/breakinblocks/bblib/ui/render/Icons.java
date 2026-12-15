package com.breakinblocks.bblib.ui.render;

import com.breakinblocks.bblib.BBLib;
import net.minecraft.resources.Identifier;

import java.util.List;

public final class Icons {
    public static final Identifier CHECK = BBLib.id("icon/check");
    public static final Identifier CLOSE = BBLib.id("icon/close");
    public static final Identifier CHEVRON_DOWN = BBLib.id("icon/chevron_down");
    public static final Identifier CHEVRON_UP = BBLib.id("icon/chevron_up");
    public static final Identifier CHEVRON_LEFT = BBLib.id("icon/chevron_left");
    public static final Identifier CHEVRON_RIGHT = BBLib.id("icon/chevron_right");
    public static final Identifier PLUS = BBLib.id("icon/plus");
    public static final Identifier MINUS = BBLib.id("icon/minus");
    public static final Identifier SEARCH = BBLib.id("icon/search");
    public static final Identifier GEAR = BBLib.id("icon/gear");
    public static final Identifier TRASH = BBLib.id("icon/trash");
    public static final Identifier INFO = BBLib.id("icon/info");
    public static final Identifier WARNING = BBLib.id("icon/warning");
    public static final Identifier ERROR = BBLib.id("icon/error");
    public static final Identifier STAR = BBLib.id("icon/star");
    public static final Identifier HOME = BBLib.id("icon/home");
    public static final Identifier MENU = BBLib.id("icon/menu");
    public static final Identifier COPY = BBLib.id("icon/copy");
    public static final Identifier EDIT = BBLib.id("icon/edit");
    public static final Identifier EYE = BBLib.id("icon/eye");
    public static final Identifier LOCK = BBLib.id("icon/lock");
    public static final Identifier DOT = BBLib.id("icon/dot");
    public static final Identifier ARROW_UP = BBLib.id("icon/arrow_up");
    public static final Identifier ARROW_DOWN = BBLib.id("icon/arrow_down");

    public static final List<Identifier> ALL = List.of(CHECK, CLOSE, CHEVRON_DOWN, CHEVRON_UP, CHEVRON_LEFT, CHEVRON_RIGHT, PLUS, MINUS, SEARCH, GEAR, TRASH, INFO, WARNING, ERROR, STAR, HOME, MENU, COPY, EDIT, EYE, LOCK, DOT, ARROW_UP, ARROW_DOWN);

    private Icons() {
    }

    public static void draw(UiGraphics g, Identifier icon, int x, int y, int size, int color) {
        g.sprite(icon, x, y, size, size, color);
    }

    public static String name(Identifier icon) {
        String path = icon.getPath();
        return path.startsWith("icon/") ? path.substring(5) : path;
    }

    public static Identifier byName(String name) {
        String key = name == null ? "" : name.strip();
        for (Identifier icon : ALL) {
            if (name(icon).equalsIgnoreCase(key)) return icon;
        }
        return DOT;
    }
}
