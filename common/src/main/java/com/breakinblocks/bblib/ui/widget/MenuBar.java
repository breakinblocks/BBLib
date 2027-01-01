package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.TextUtil;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class MenuBar extends Widget {
    public static final int DEFAULT_HEIGHT = 12;

    private record Menu(Supplier<Component> title, Supplier<List<MenuItem>> items) {
    }

    private final List<Menu> menus = new ArrayList<>();
    private int titlePadding = 6;
    private boolean background = true;
    private int openIndex = -1;
    @Nullable
    private ContextMenu open;

    public MenuBar menu(String title, Supplier<List<MenuItem>> items) {
        return menu(Component.literal(title), items);
    }

    public MenuBar menu(Component title, Supplier<List<MenuItem>> items) {
        menus.add(new Menu(() -> title, items));
        invalidateLayout();
        return this;
    }

    public MenuBar menu(Supplier<Component> title, Supplier<List<MenuItem>> items) {
        menus.add(new Menu(title, items));
        invalidateLayout();
        return this;
    }

    public MenuBar titlePadding(int padding) {
        this.titlePadding = Math.max(0, padding);
        return this;
    }

    public MenuBar background(boolean draw) {
        this.background = draw;
        return this;
    }

    public int menuCount() {
        return menus.size();
    }

    public Component titleOf(int index) {
        return menus.get(index).title().get();
    }

    public boolean isMenuOpen() {
        return open != null && open.isOpen();
    }

    public int openIndex() {
        return isMenuOpen() ? openIndex : -1;
    }

    private int titleWidth(int index) {
        return TextUtil.font().width(titleOf(index)) + titlePadding * 2;
    }

    public Rect titleRect(int index) {
        int x = 0;
        for (int i = 0; i < index; i++) {
            x += titleWidth(i);
        }
        return new Rect(x, 0, titleWidth(index), height());
    }

    public int titleAt(double lx, double ly) {
        if (ly < 0 || ly >= height() || lx < 0) return -1;
        int x = 0;
        for (int i = 0; i < menus.size(); i++) {
            int w = titleWidth(i);
            if (lx < x + w) return i;
            x += w;
        }
        return -1;
    }

    public void openMenu(int index) {
        UiRoot root = root();
        if (root == null || index < 0 || index >= menus.size()) return;
        List<MenuItem> items = menus.get(index).items().get();
        if (items == null || items.isEmpty()) {
            closeMenu();
            return;
        }
        Rect title = titleRect(index);
        open = root.openContextMenu(items, this, title.x(), height());
        openIndex = index;
    }

    public void closeMenu() {
        UiRoot root = root();
        if (isMenuOpen() && root != null) root.closeContextMenu();
        open = null;
        openIndex = -1;
    }

    @Override
    protected Size measure() {
        int w = 0;
        for (int i = 0; i < menus.size(); i++) {
            w += titleWidth(i);
        }
        return new Size(width() > 0 ? width() : w, height() > 0 ? height() : DEFAULT_HEIGHT);
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect r = localRect();
        if (background) {
            Painter.surface(g, r, SurfaceKind.MENU_BAR);
            g.hLine(0, r.w() - 1, r.h() - 1, g.color(ColorToken.BORDER_SOFT));
        }
        int active = openIndex();
        if (active >= 0) {
            int under = titleAt(g.localMouseX(), g.localMouseY());
            if (under >= 0 && under != active) {
                openMenu(under);
                active = openIndex();
            }
        }
        int hoveredTitle = isHovered() ? titleAt(g.localMouseX(), g.localMouseY()) : -1;
        for (int i = 0; i < menus.size(); i++) {
            Rect title = titleRect(i);
            if (i == active) {
                Painter.selectionTint(g, title);
            } else if (i == hoveredTitle) {
                Painter.hoverTint(g, title);
            }
            g.text(titleOf(i), title.x() + titlePadding, TextUtil.centerY(r.h()), g.color(i == active ? ColorToken.ACCENT : ColorToken.TEXT));
        }
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (button != 0) return false;
        int index = titleAt(lx, ly);
        if (index < 0) return false;
        if (index == openIndex()) {
            closeMenu();
        } else {
            openMenu(index);
        }
        return true;
    }
}
