package com.breakinblocks.bblib.ui.render;

import com.breakinblocks.bblib.BBLib;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public final class Icons {
    public static final ResourceLocation CHECK = BBLib.id("icon/check");
    public static final ResourceLocation CLOSE = BBLib.id("icon/close");
    public static final ResourceLocation CHEVRON_DOWN = BBLib.id("icon/chevron_down");
    public static final ResourceLocation CHEVRON_UP = BBLib.id("icon/chevron_up");
    public static final ResourceLocation CHEVRON_LEFT = BBLib.id("icon/chevron_left");
    public static final ResourceLocation CHEVRON_RIGHT = BBLib.id("icon/chevron_right");
    public static final ResourceLocation PLUS = BBLib.id("icon/plus");
    public static final ResourceLocation MINUS = BBLib.id("icon/minus");
    public static final ResourceLocation SEARCH = BBLib.id("icon/search");
    public static final ResourceLocation GEAR = BBLib.id("icon/gear");
    public static final ResourceLocation TRASH = BBLib.id("icon/trash");
    public static final ResourceLocation INFO = BBLib.id("icon/info");
    public static final ResourceLocation WARNING = BBLib.id("icon/warning");
    public static final ResourceLocation ERROR = BBLib.id("icon/error");
    public static final ResourceLocation STAR = BBLib.id("icon/star");
    public static final ResourceLocation HOME = BBLib.id("icon/home");
    public static final ResourceLocation MENU = BBLib.id("icon/menu");
    public static final ResourceLocation COPY = BBLib.id("icon/copy");
    public static final ResourceLocation EDIT = BBLib.id("icon/edit");
    public static final ResourceLocation EYE = BBLib.id("icon/eye");
    public static final ResourceLocation LOCK = BBLib.id("icon/lock");
    public static final ResourceLocation DOT = BBLib.id("icon/dot");
    public static final ResourceLocation ARROW_UP = BBLib.id("icon/arrow_up");
    public static final ResourceLocation ARROW_DOWN = BBLib.id("icon/arrow_down");

    public static final List<ResourceLocation> ALL = List.of(CHECK, CLOSE, CHEVRON_DOWN, CHEVRON_UP, CHEVRON_LEFT, CHEVRON_RIGHT, PLUS, MINUS, SEARCH, GEAR, TRASH, INFO, WARNING, ERROR, STAR, HOME, MENU, COPY, EDIT, EYE, LOCK, DOT, ARROW_UP, ARROW_DOWN);

    private Icons() {
    }

    public static void draw(UiGraphics g, ResourceLocation icon, int x, int y, int size, int color) {
        g.sprite(icon, x, y, size, size, color);
    }

    public static String name(ResourceLocation icon) {
        String path = icon.getPath();
        return path.startsWith("icon/") ? path.substring(5) : path;
    }

    public static ResourceLocation byName(String name) {
        String key = name == null ? "" : name.strip();
        for (ResourceLocation icon : ALL) {
            if (name(icon).equalsIgnoreCase(key)) return icon;
        }
        return DOT;
    }
}
