package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.Behavior;
import com.breakinblocks.bblib.ui.core.Widget;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public final class HoverCard implements Behavior {
    private final Supplier<Widget> content;
    private long openDelay = 400L;
    private long closeDelay = 200L;
    private long hoverSince = -1L;
    private long leaveSince = -1L;
    private boolean suppressed;
    @Nullable
    private Popover popover;

    private HoverCard(Supplier<Widget> content) {
        this.content = content;
    }

    public static HoverCard attach(Widget widget, Supplier<Widget> content) {
        HoverCard card = new HoverCard(content);
        widget.behavior(card);
        return card;
    }

    public HoverCard delays(long openMillis, long closeMillis) {
        this.openDelay = Math.max(0L, openMillis);
        this.closeDelay = Math.max(0L, closeMillis);
        return this;
    }

    public void detach(Widget widget) {
        widget.removeBehavior(this);
        dismiss();
    }

    public boolean isShowing() {
        return popover != null && popover.isOpen();
    }

    public void dismiss() {
        Popover current = popover;
        popover = null;
        hoverSince = -1L;
        leaveSince = -1L;
        if (current != null) current.close();
    }

    @Override
    public void tick(Widget widget) {
        long now = Util.getMillis();
        boolean over = widget.isHovered() && widget.isInteractive();
        if (popover != null && !popover.isOpen()) {
            popover = null;
            suppressed = true;
            leaveSince = -1L;
        }
        if (popover == null) {
            leaveSince = -1L;
            if (!over) {
                hoverSince = -1L;
                suppressed = false;
                return;
            }
            if (suppressed) return;
            if (hoverSince < 0L) hoverSince = now;
            if (now - hoverSince >= openDelay) {
                hoverSince = -1L;
                show(widget);
            }
            return;
        }
        if (!widget.isVisible() || widget.root() == null) {
            dismiss();
            return;
        }
        boolean inside = over || popover.isHovered();
        if (inside) {
            leaveSince = -1L;
            return;
        }
        if (leaveSince < 0L) leaveSince = now;
        if (now - leaveSince >= closeDelay) {
            dismiss();
        }
    }

    private void show(Widget widget) {
        Widget built = content.get();
        if (built == null) return;
        Popover opened = Popover.open(widget, built, false);
        popover = opened.isOpen() ? opened : null;
    }
}
