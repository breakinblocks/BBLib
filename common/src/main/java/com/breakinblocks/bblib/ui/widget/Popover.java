package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.LayerOptions;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.layout.AnchorLayout;
import org.jetbrains.annotations.Nullable;

public class Popover extends Panel {
    private static final int GAP = 2;
    private static final int MARGIN = 4;

    private final Widget content;
    private boolean open;
    @Nullable
    private Runnable onClose;

    private Popover(Widget content) {
        this.content = content;
        chrome(Chrome.POPOVER);
        padding(4);
        layout(AnchorLayout.INSTANCE);
        add(content, LayoutData.filled());
    }

    public static Popover open(Widget anchor, Widget content) {
        return open(anchor, content, true);
    }

    public static Popover open(Widget anchor, Widget content, boolean dismissOnOutsideClick) {
        Popover popover = new Popover(content);
        UiRoot root = anchor.root();
        if (root == null) return popover;
        Rect screen = root.screenRectLocal().offset(-root.contentOriginX(), -root.contentOriginY());
        Size preferred = content.preferredSize();
        int extraW = popover.chromeInset() * 2 + popover.padding().horizontal();
        int extraH = popover.chromeInset() * 2 + popover.padding().vertical();
        int w = Math.min(preferred.w() + extraW, Math.max(20, screen.w() - MARGIN * 2));
        int h = Math.min(preferred.h() + extraH, Math.max(20, screen.h() - MARGIN * 2));
        popover.setSize(w, h);
        int anchorX = (int) Math.round(root.toChildX(anchor.toScreenX(0) - root.x()));
        int anchorTop = (int) Math.round(root.toChildY(anchor.toScreenY(0) - root.y()));
        int anchorBottom = (int) Math.round(root.toChildY(anchor.toScreenY(anchor.height()) - root.y()));
        int y = anchorBottom + GAP;
        if (y + h > screen.bottom() - MARGIN && anchorTop - GAP - h >= screen.y() + MARGIN) {
            y = anchorTop - GAP - h;
        }
        popover.setPos(anchorX, y);
        root.clampWithMargin(popover, MARGIN);
        popover.open = true;
        root.pushLayer(popover, LayerOptions.popup().closeOnOutsideClick(dismissOnOutsideClick).onClose(popover::closed));
        return popover;
    }

    public Widget content() {
        return content;
    }

    public boolean isOpen() {
        return open;
    }

    public Popover onClose(@Nullable Runnable onClose) {
        this.onClose = onClose;
        return this;
    }

    public void close() {
        if (!open) return;
        UiRoot root = root();
        if (root != null) {
            root.removeLayer(this);
        } else {
            closed();
        }
    }

    private void closed() {
        if (!open) return;
        open = false;
        if (onClose != null) onClose.run();
    }
}
