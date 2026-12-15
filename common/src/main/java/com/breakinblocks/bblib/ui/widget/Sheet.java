package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.anim.AnimatedFloat;
import com.breakinblocks.bblib.ui.anim.Motion;
import com.breakinblocks.bblib.ui.core.LayerOptions;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class Sheet extends Panel {
    public enum Side {
        LEFT,
        RIGHT,
        TOP,
        BOTTOM
    }

    private Side side = Side.RIGHT;
    private int extent = 160;
    @Nullable
    private Component title;
    private final Panel drawer = new Panel();
    private final Label titleLabel;
    private final Panel content = new Panel();
    private final AnimatedFloat progress = new AnimatedFloat(0f);
    private boolean opened;
    private boolean closing;
    @Nullable
    private Runnable onClose;

    public Sheet() {
        this(null);
    }

    public Sheet(@Nullable Component title) {
        this.title = title;
        overflowWarnings(false);

        drawer.chrome(Chrome.PANEL);
        drawer.chromeSurface(SurfaceKind.SHEET);
        drawer.padding(6);
        drawer.overflowWarnings(false);
        drawer.layout(LinearLayout.vertical(4).fillCross(true));

        Panel titleRow = new Panel();
        titleRow.layout(LinearLayout.horizontal(2).crossAlign(Align.CENTER));
        titleLabel = new Label(() -> this.title == null ? Component.empty() : this.title).title();
        titleLabel.fitToWidth(true);
        titleRow.add(titleLabel, LayoutData.weighted(1f));
        Button close = new Button(Component.literal("x"), this::close).ghost();
        close.tooltip(Component.translatable("gui.bblib.sheet.close"));
        titleRow.add(close, LayoutData.create().size(14, 14));

        content.layout(LinearLayout.vertical(4));

        drawer.add(titleRow);
        drawer.add(content, LayoutData.weighted(1f));
        add(drawer);
    }

    public Sheet(Side side, int extent, @Nullable Component title) {
        this(title);
        this.side = side;
        this.extent = Math.max(40, extent);
    }

    public Sheet side(Side side) {
        this.side = side;
        return this;
    }

    public Side side() {
        return side;
    }

    public Sheet extent(int pixels) {
        this.extent = Math.max(40, pixels);
        return this;
    }

    public int extent() {
        return extent;
    }

    public Sheet title(@Nullable Component title) {
        this.title = title;
        return this;
    }

    @Nullable
    public Component title() {
        return title;
    }

    public Sheet onClose(@Nullable Runnable onClose) {
        this.onClose = onClose;
        return this;
    }

    public Panel content() {
        return content;
    }

    public boolean isOpen() {
        return opened;
    }

    public Sheet open(UiRoot root) {
        if (opened) return this;
        opened = true;
        closing = false;
        progress.set(0f);
        fitToScreen(root);
        placeDrawer(0f);
        root.pushLayer(this, LayerOptions.modal()
                .scrim(false)
                .closeOnOutsideClick(false)
                .closeOnEscape(false)
                .onClose(this::finished));
        return this;
    }

    public void close() {
        if (!opened || closing) return;
        UiRoot root = root();
        if (root == null) return;
        closing = true;
        Motion.follow(progress, 0f, root.theme());
        if (!progress.isAnimating()) {
            root.removeLayer(this);
        }
    }

    private void finished() {
        boolean wasOpen = opened;
        opened = false;
        closing = false;
        if (wasOpen && onClose != null) onClose.run();
    }

    private void fitToScreen(UiRoot root) {
        Rect screen = root.screenRectLocal().offset(-root.contentOriginX(), -root.contentOriginY());
        setBounds(screen);
    }

    private void placeDrawer(float amount) {
        int w = width();
        int h = height();
        int size = switch (side) {
            case LEFT, RIGHT -> Math.min(extent, w);
            case TOP, BOTTOM -> Math.min(extent, h);
        };
        int shown = Math.round(size * amount);
        Rect bounds = switch (side) {
            case LEFT -> new Rect(shown - size, 0, size, h);
            case RIGHT -> new Rect(w - shown, 0, size, h);
            case TOP -> new Rect(0, shown - size, w, size);
            case BOTTOM -> new Rect(0, h - shown, w, size);
        };
        drawer.setBounds(bounds);
    }

    @Override
    protected void beforeRender(UiGraphics g) {
        UiRoot root = root();
        if (root != null) fitToScreen(root);
        float amount = Motion.follow(progress, closing ? 0f : 1f, g.theme());
        placeDrawer(amount);
        super.beforeRender(g);
    }

    @Override
    protected void onTick() {
        if (closing && !progress.isAnimating()) {
            UiRoot root = root();
            if (root != null) root.removeLayer(this);
        }
    }

    @Override
    protected void paintBackground(UiGraphics g) {
        g.pushAlpha(progress.get());
        Painter.scrim(g, localRect());
        g.popAlpha();
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (!drawer.bounds().contains(lx, ly)) {
            close();
        }
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int scanCode, int modifiers) {
        if (key == InputConstants.KEY_ESCAPE) {
            close();
            return true;
        }
        return false;
    }
}
