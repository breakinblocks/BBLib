package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.anim.AnimatedFloat;
import com.breakinblocks.bblib.ui.anim.Motion;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.Layout;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceState;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.util.UiSounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

public class Accordion extends Panel {
    private final List<Section> sections = new ArrayList<>();
    private boolean multiple;
    @Nullable
    private BiConsumer<Integer, Boolean> onToggle;

    private final class Section {
        final Header header;
        final Body body;
        final Widget content;
        final AnimatedFloat amount = new AnimatedFloat(0f);
        boolean open;

        Section(Component title, Widget content) {
            this.header = new Header(this, title);
            this.body = new Body();
            this.content = content;
            this.body.add(content);
            this.body.setVisible(false);
        }

        float progress() {
            return amount.get();
        }

        int contentHeight(int width) {
            return Layout.childMain(content, Axis.VERTICAL, width);
        }

        int bodyHeight(int width) {
            if (!body.isVisible() && !open) return 0;
            return Math.round(contentHeight(width) * progress());
        }
    }

    private static final class Body extends Panel {
        Body() {
            clip(true);
            overflowWarnings(false);
        }
    }

    private final class Header extends Widget {
        final Section section;
        final Component title;

        Header(Section section, Component title) {
            this.section = section;
            this.title = title;
            focusable(true);
        }

        @Override
        public CursorType cursor() {
            return CursorType.HAND;
        }

        @Override
        protected void paint(UiGraphics g) {
            Rect r = localRect();
            int flags = SurfaceState.of(isEnabled(), isHovered(), false, false, isFocused());
            var style = Painter.surface(g, r, SurfaceKind.ACCORDION_HEADER, flags);
            int color = style.textOr(g.color(ColorToken.TEXT));
            int chevronSpace = 16;
            String text = g.fit(title, Math.max(0, r.w() - chevronSpace - 8));
            g.text(text, r.x() + 6, r.y() + TextUtil.centerY(r.h()), color, false);
            drawChevron(g, r.right() - 11, r.centerY(), section.progress(), color);
        }

        @Override
        protected boolean onMouseClicked(double lx, double ly, int button) {
            if (button != 0) return false;
            requestFocus();
            UiSounds.click();
            toggle(section);
            return true;
        }

        @Override
        protected boolean onKeyPressed(int key, int scanCode, int modifiers) {
            if (!isFocused()) return false;
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_SPACE) {
                UiSounds.click();
                toggle(section);
                return true;
            }
            return false;
        }
    }

    private static void drawChevron(UiGraphics g, int x, int centerY, float open, int color) {
        int closedColor = fade(g, color, 1f - open);
        int openColor = fade(g, color, open);
        if (open < 0.999f) {
            for (int i = 0; i < 3; i++) {
                g.fill(x + i, centerY - 2 + i, x + i + 1, centerY + 3 - i, closedColor);
            }
        }
        if (open > 0.001f) {
            for (int i = 0; i < 3; i++) {
                g.fill(x - 2 + i, centerY - 1 + i, x + 3 - i, centerY + i, openColor);
            }
        }
    }

    private static int fade(UiGraphics g, int color, float factor) {
        int alpha = Math.round(((color >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, factor)));
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    private final class StackLayout implements Layout {
        private int headerHeight() {
            UiRoot root = root();
            return Math.max(12, (root != null ? root.theme().rowHeight() : 12) + 2);
        }

        @Override
        public void apply(Panel panel, Rect content) {
            int y = content.y();
            int hh = headerHeight();
            int w = content.w();
            for (Section section : sections) {
                section.header.setBounds(new Rect(content.x(), y, w, hh));
                y += hh;
                int bh = section.bodyHeight(w);
                if (section.body.isVisible()) {
                    section.body.setBounds(new Rect(content.x(), y, w, bh));
                    section.content.setBounds(new Rect(0, 0, w, section.contentHeight(w)));
                    y += bh;
                }
            }
        }

        @Override
        public Size measure(Panel panel) {
            int hh = headerHeight();
            int w = 0;
            int h = 0;
            for (Section section : sections) {
                w = Math.max(w, Layout.childSize(section.content).w());
                w = Math.max(w, TextUtil.font().width(section.header.title) + 24);
                h += hh;
            }
            int contentW = Math.max(w, 1);
            for (Section section : sections) {
                h += section.bodyHeight(contentW);
            }
            return new Size(w, h);
        }
    }

    public Accordion() {
        layout(new StackLayout());
        overflowWarnings(false);
    }

    public Accordion add(Component title, Widget content) {
        return add(title, content, false);
    }

    public Accordion add(Component title, Widget content, boolean open) {
        Section section = new Section(title, content);
        sections.add(section);
        super.add(section.header);
        super.add(section.body);
        if (open) setOpen(sections.size() - 1, true);
        return this;
    }

    public Accordion multiple(boolean multiple) {
        this.multiple = multiple;
        if (!multiple) {
            boolean seen = false;
            for (Section section : sections) {
                if (section.open) {
                    if (seen) applyOpen(section, false);
                    seen = true;
                }
            }
        }
        return this;
    }

    public boolean multiple() {
        return multiple;
    }

    public Accordion onToggle(@Nullable BiConsumer<Integer, Boolean> onToggle) {
        this.onToggle = onToggle;
        return this;
    }

    public int sectionCount() {
        return sections.size();
    }

    public boolean isOpen(int index) {
        return index >= 0 && index < sections.size() && sections.get(index).open;
    }

    public void setOpen(int index, boolean open) {
        if (index < 0 || index >= sections.size()) return;
        Section section = sections.get(index);
        if (section.open == open) return;
        if (open && !multiple) {
            for (Section other : sections) {
                if (other != section && other.open) applyOpen(other, false);
            }
        }
        applyOpen(section, open);
    }

    public void toggle(int index) {
        if (index < 0 || index >= sections.size()) return;
        setOpen(index, !sections.get(index).open);
    }

    private void toggle(Section section) {
        setOpen(sections.indexOf(section), !section.open);
    }

    private void applyOpen(Section section, boolean open) {
        section.open = open;
        UiRoot root = root();
        if (open) section.body.setVisible(true);
        if (root != null) {
            Motion.follow(section.amount, open ? 1f : 0f, root.theme());
        } else {
            section.amount.set(open ? 1f : 0f);
        }
        if (!open && !section.amount.isAnimating()) section.body.setVisible(false);
        requestLayout();
        if (onToggle != null) onToggle.accept(sections.indexOf(section), open);
    }

    private boolean settle() {
        boolean animating = false;
        for (Section section : sections) {
            if (section.amount.isAnimating()) {
                animating = true;
            } else if (!section.open && section.body.isVisible()) {
                section.body.setVisible(false);
                animating = true;
            }
        }
        return animating;
    }

    @Override
    public int measureAlong(Axis axis, int crossSize) {
        if (axis != Axis.VERTICAL || crossSize <= 0) return 0;
        UiRoot root = root();
        int hh = Math.max(12, (root != null ? root.theme().rowHeight() : 12) + 2);
        int inner = crossSize - padding().horizontal() - chromeInset() * 2;
        int total = 0;
        for (Section section : sections) {
            total += hh + section.bodyHeight(Math.max(1, inner));
        }
        return total + padding().vertical() + chromeInset() * 2;
    }

    @Override
    protected void beforeRender(UiGraphics g) {
        if (settle()) requestLayout();
        super.beforeRender(g);
    }

    @Override
    protected void onTick() {
        if (settle()) requestLayout();
    }
}
