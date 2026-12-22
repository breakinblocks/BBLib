package com.breakinblocks.bblib.ui.screen;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.color.Theme;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.Committable;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.MenuButtons;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

public abstract class BBContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected final UiRoot root;
    private boolean resumeContent;
    private boolean drawWindowChrome = true;
    private boolean drawVanillaLabels;
    private boolean drawTitleStrip = true;
    @Nullable
    private UiGraphics frame;

    protected BBContainerScreen(T menu, Inventory inventory, Component title, int imageWidth, int imageHeight) {
        this(menu, inventory, title, imageWidth, imageHeight, Themes.getDefault());
    }

    protected BBContainerScreen(T menu, Inventory inventory, Component title, int imageWidth, int imageHeight, Theme theme) {
        super(menu, inventory, title);
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        this.root = new UiRoot(theme);
        this.root.onCloseRequest(this::onClose);
        this.inventoryLabelY = imageHeight - 94;
    }

    protected abstract void build(UiRoot root);

    public UiRoot root() {
        return root;
    }

    public Theme theme() {
        return root.theme();
    }

    protected void windowChrome(boolean draw) {
        this.drawWindowChrome = draw;
    }

    protected void vanillaLabels(boolean draw) {
        this.drawVanillaLabels = draw;
    }

    protected void titleStrip(boolean draw) {
        this.drawTitleStrip = draw;
    }

    protected Rect titleStripRect() {
        return new Rect(4, 4, imageWidth - 8, root.theme().headerHeight());
    }

    protected void sendButton(int id) {
        MenuButtons.send(menu, id);
    }

    @Override
    protected void init() {
        super.init();
        if (resumeContent) {
            resumeContent = false;
            if (width == root.screenWidth() && height == root.screenHeight() && !root.children().isEmpty()) {
                root.layoutNow();
                return;
            }
        }
        root.closeAllLayers();
        root.clear();
        root.setBounds(new Rect(leftPos, topPos, imageWidth, imageHeight));
        root.setScreenSize(width, height);
        build(root);
        root.layoutNow();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (frame != null) {
            UiGraphics g = frame;
            frame = null;
            root.renderLayersAndTooltip(g);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        UiGraphics g = root.beginFrame(graphics, mouseX, mouseY, partialTick);
        frame = g;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        if (drawVanillaLabels) {
            super.renderLabels(graphics, mouseX, mouseY);
        }
    }

    protected void paintWindow(UiGraphics g) {
        if (drawWindowChrome) {
            Painter.window(g, root.localRect());
        }
        if (drawTitleStrip) {
            Rect strip = titleStripRect();
            Painter.inset(g, strip);
            g.centeredText(g.headerText(title, strip.w() - 8), strip.centerX(), strip.y() + (strip.h() - 7) / 2, g.color(ColorToken.TEXT_TITLE), g.theme().textShadow());
        }
    }

    protected void installWindowBackground() {
        root.background((panel, g) -> paintWindow(g));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        root.tick();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (root.handleMouseClicked(mouseX, mouseY, button)) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (root.handleMouseReleased(mouseX, mouseY, button)) return true;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (root.handleMouseDragged(mouseX, mouseY, button, dragX, dragY)) return true;
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (root.handleMouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        root.handleMouseMoved(mouseX, mouseY);
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (root.handleKeyPressed(keyCode, scanCode, modifiers)) return true;
        if (keyCode == InputConstants.KEY_ESCAPE && root.hasLayers()) {
            root.popLayer();
            return true;
        }
        if (keyCode != InputConstants.KEY_ESCAPE && root.wantsTextInput()) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (root.handleKeyReleased(keyCode, scanCode, modifiers)) return true;
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (root.handleCharTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void onClose() {
        root.forEachDescendant(w -> {
            if (w instanceof Committable field) {
                field.commitIfDirty();
            }
        });
        super.onClose();
        resumeContent = false;
    }

    @Override
    public void removed() {
        root.closeAllLayers();
        root.releaseCapture();
        root.clearHover();
        resumeContent = true;
        super.removed();
        BBLibCursor.reset();
    }
}
