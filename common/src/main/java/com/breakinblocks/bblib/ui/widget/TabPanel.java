package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.anim.AnimatedFloat;
import com.breakinblocks.bblib.ui.anim.Motion;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.layout.AnchorLayout;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.util.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class TabPanel extends Panel {
    public record Tab(Supplier<Component> title, Widget content, @Nullable BooleanSupplier available) {
        public boolean isAvailable() {
            return available == null || available.getAsBoolean();
        }
    }

    public enum TabStyle {
        DEFAULT,
        UNDERLINE,
        PILL;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static TabStyle parse(String text) {
            for (TabStyle style : values()) {
                if (style.id().equalsIgnoreCase(text == null ? "" : text.strip())) return style;
            }
            return DEFAULT;
        }
    }

    private final List<Tab> tabs = new ArrayList<>();
    private TabStyle tabStyle = TabStyle.DEFAULT;
    private final AnimatedFloat indicatorX = new AnimatedFloat(-1f);
    private final AnimatedFloat indicatorW = new AnimatedFloat(0f);
    private int selected;
    private int stripHeight = 14;
    private int tabPadding = 6;
    @Nullable
    private Consumer<Integer> onChange;

    public TabPanel() {
        layout(AnchorLayout.INSTANCE);
    }

    public TabPanel(Rect bounds) {
        this();
        bounds(bounds);
    }

    public TabPanel stripHeight(int height) {
        this.stripHeight = height;
        requestLayout();
        return this;
    }

    public TabPanel tabStyle(TabStyle style) {
        this.tabStyle = style == null ? TabStyle.DEFAULT : style;
        return this;
    }

    public TabStyle tabStyle() {
        return tabStyle;
    }

    public TabPanel underline() {
        return tabStyle(TabStyle.UNDERLINE);
    }

    public TabPanel pill() {
        return tabStyle(TabStyle.PILL);
    }

    public TabPanel onChange(Consumer<Integer> onChange) {
        this.onChange = onChange;
        return this;
    }

    public TabPanel addTab(Component title, Widget content) {
        return addTab(() -> title, content, null);
    }

    public TabPanel addTab(Supplier<Component> title, Widget content, @Nullable BooleanSupplier available) {
        Tab tab = new Tab(title, content, available);
        tabs.add(tab);
        int index = tabs.size() - 1;
        content.layout(LayoutData.filled());
        content.visibleWhen(() -> selected == index && tab.isAvailable());
        add(content);
        return this;
    }

    public int selectedIndex() {
        return selected;
    }

    public void select(int index) {
        if (index < 0 || index >= tabs.size() || !tabs.get(index).isAvailable()) return;
        if (selected != index) {
            selected = index;
            requestLayout();
            if (onChange != null) onChange.accept(index);
        }
    }

    public void selectNext(int delta) {
        if (tabs.isEmpty()) return;
        int index = selected;
        for (int i = 0; i < tabs.size(); i++) {
            index = Math.floorMod(index + delta, tabs.size());
            if (tabs.get(index).isAvailable()) {
                select(index);
                return;
            }
        }
    }

    public List<Tab> tabs() {
        return List.copyOf(tabs);
    }

    @Override
    public Rect contentRect() {
        return super.contentRect().splitTop(stripHeight);
    }

    @Override
    protected Size measure() {
        int w = 0;
        int h = 0;
        for (Tab tab : tabs) {
            Size size = tab.content().preferredSize();
            w = Math.max(w, size.w());
            h = Math.max(h, size.h());
        }
        int inset = chromeInset();
        return new Size(Math.round(w * scale()) + padding().horizontal() + inset * 2,
                Math.round(h * scale()) + padding().vertical() + inset * 2 + headerHeightEstimate() + stripHeight);
    }

    private List<Rect> tabRects() {
        List<Rect> rects = new ArrayList<>();
        Rect strip = super.contentRect().topPart(stripHeight);
        Font font = Minecraft.getInstance().font;
        int x = strip.x();
        for (Tab tab : tabs) {
            if (!tab.isAvailable()) {
                rects.add(Rect.EMPTY);
                continue;
            }
            int w = font.width(tab.title().get()) + tabPadding * 2;
            rects.add(new Rect(x, strip.y(), w, stripHeight));
            x += w + 1;
        }
        return rects;
    }

    @Override
    protected void paintBackground(UiGraphics g) {
        super.paintBackground(g);
        List<Rect> rects = tabRects();
        double mx = g.localMouseX();
        double my = g.localMouseY();
        String kind = SurfaceKind.variant(SurfaceKind.TAB, tabStyle == TabStyle.DEFAULT ? "" : tabStyle.id());
        for (int i = 0; i < tabs.size(); i++) {
            Rect r = rects.get(i);
            if (r.isEmpty()) continue;
            boolean isSelected = i == selected;
            boolean hovered = isHovered() && r.contains(mx, my);
            Painter.ButtonState state = new Painter.ButtonState(true, hovered, false, isSelected, false);
            Painter.button(g, r, state, kind);
            int color = Painter.buttonTextColor(g, state, kind);
            g.text(tabs.get(i).title().get(), r.x() + tabPadding, r.y() + TextUtil.centerY(r.h()), color);
        }
        Rect content = contentRect();
        g.fill(content.x(), content.y() - 1, content.right(), content.y(), g.color(ColorToken.BORDER_SOFT));
        if (tabStyle == TabStyle.UNDERLINE && selected >= 0 && selected < rects.size() && !rects.get(selected).isEmpty()) {
            Rect target = rects.get(selected);
            if (indicatorX.target() < 0f) {
                indicatorX.set(target.x());
                indicatorW.set(target.w());
            }
            float x = Motion.follow(indicatorX, target.x(), g.theme(), 1.6f);
            float w = Motion.follow(indicatorW, target.w(), g.theme(), 1.6f);
            Painter.surface(g, new Rect(Math.round(x) + 2, target.bottom() - 2, Math.max(2, Math.round(w) - 4), 2), SurfaceKind.TAB_INDICATOR);
        }
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (button != 0) return false;
        List<Rect> rects = tabRects();
        for (int i = 0; i < rects.size(); i++) {
            if (rects.get(i).contains(lx, ly)) {
                UiSounds.click();
                select(i);
                return true;
            }
        }
        return false;
    }
}
