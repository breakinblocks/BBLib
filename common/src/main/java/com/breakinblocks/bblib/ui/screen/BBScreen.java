package com.breakinblocks.bblib.ui.screen;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.color.Theme;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.Committable;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.ClientTasks;
import com.breakinblocks.bblib.ui.widget.CommandPalette;
import com.breakinblocks.bblib.ui.widget.Window;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public abstract class BBScreen extends Screen {
    protected final UiRoot root;
    private boolean resumeContent;
    @Nullable
    protected Screen parent;
    private boolean pauses;
    private boolean dimBackground = true;
    private boolean blurBackground;
    private boolean returnToParent = true;
    private boolean closeWhenEmpty = true;
    private boolean hadContent;
    private boolean cursorRecorded;
    private double savedCursorX;
    private double savedCursorY;
    private boolean opened;

    protected BBScreen(Component title) {
        this(title, Minecraft.getInstance().screen, Themes.getDefault());
    }

    protected BBScreen(Component title, @Nullable Screen parent) {
        this(title, parent, Themes.getDefault());
    }

    protected BBScreen(Component title, @Nullable Screen parent, Theme theme) {
        super(title);
        this.parent = parent;
        this.root = new UiRoot(theme);
        this.root.onCloseRequest(this::close);
    }

    protected abstract void build(UiRoot root);

    public UiRoot root() {
        return root;
    }

    public Theme theme() {
        return root.theme();
    }

    public void setTheme(Theme theme) {
        root.setTheme(theme);
    }

    @Nullable
    public Screen getParentScreen() {
        return parent;
    }

    public void setParent(@Nullable Screen parent) {
        this.parent = parent;
    }

    @Nullable
    public Screen effectiveParent() {
        if (parent instanceof ChatScreen) return null;
        if (parent instanceof BusyScreen busy) return busy.effectiveParent();
        return parent;
    }

    protected BBScreen pauses(boolean pauses) {
        this.pauses = pauses;
        return this;
    }

    protected BBScreen dimBackground(boolean dim) {
        this.dimBackground = dim;
        return this;
    }

    protected BBScreen blurBackground(boolean blur) {
        this.blurBackground = blur;
        return this;
    }

    protected BBScreen closeWhenEmpty(boolean close) {
        this.closeWhenEmpty = close;
        return this;
    }

    private boolean hasContent() {
        return !root.children().isEmpty() || !root.layers().isEmpty();
    }

    private void closeIfEmpty() {
        if (!closeWhenEmpty || !isCurrent()) return;
        if (hasContent()) {
            hadContent = true;
        } else if (hadContent) {
            hadContent = false;
            onClose();
        }
    }

    public BBScreen returnToParent(boolean value) {
        this.returnToParent = value;
        return this;
    }

    public boolean returnsToParent() {
        return returnToParent;
    }

    public boolean isCurrent() {
        return Minecraft.getInstance().screen == this;
    }

    public void openIfNotCurrent() {
        if (!isCurrent()) {
            Minecraft.getInstance().setScreen(this);
        }
    }

    public void openLater() {
        ClientTasks.later(this::openIfNotCurrent);
    }

    public Runnable openAfter(Runnable action) {
        return () -> {
            action.run();
            openIfNotCurrent();
        };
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
        if (!opened) {
            opened = true;
            Minecraft mc = Minecraft.getInstance();
            savedCursorX = mc.mouseHandler.xpos();
            savedCursorY = mc.mouseHandler.ypos();
            cursorRecorded = true;
        }
        root.closeAllLayers();
        root.clear();
        root.setBounds(new Rect(0, 0, width, height));
        root.setScreenSize(width, height);
        build(root);
        root.layoutNow();
        hadContent = hasContent();
    }

    public Widget openWindow(Window window) {
        root.add(window);
        root.clampToScreen(window);
        return window;
    }

    public void openCentered(Window window) {
        root.add(window);
        root.centerOnScreen(window);
    }

    public void pushModal(Widget widget) {
        root.centerOnScreen(widget);
        root.pushLayer(widget);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (dimBackground) {
            if (blurBackground || root.theme().blurBackground()) {
                renderBackground(graphics, mouseX, mouseY, partialTick);
            } else if (minecraft != null && minecraft.level != null) {
                graphics.fill(0, 0, width, height, root.theme().color(ColorToken.OVERLAY_DIM));
            } else {
                renderPanorama(graphics, partialTick);
                renderBlurredBackground(partialTick);
                renderMenuBackground(graphics);
            }
        }
        root.renderFrame(graphics, mouseX, mouseY, partialTick);
        renderOverlay(graphics, mouseX, mouseY, partialTick);
    }

    protected void renderOverlay(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void tick() {
        super.tick();
        root.tick();
        closeIfEmpty();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 3) {
            if (root.handleEscape()) {
                closeIfEmpty();
            } else {
                onEscape();
            }
            return true;
        }
        if (root.handleMouseClicked(mouseX, mouseY, button)) {
            closeIfEmpty();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (root.handleMouseReleased(mouseX, mouseY, button)) {
            closeIfEmpty();
            return true;
        }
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
        if (root.handleKeyPressed(keyCode, scanCode, modifiers)) {
            closeIfEmpty();
            return true;
        }
        if (keyCode == InputConstants.KEY_K && (modifiers & 2) != 0 && openCommandPalette()) {
            return true;
        }
        if (keyCode == InputConstants.KEY_ESCAPE && shouldCloseOnEsc()) {
            onEscape();
            return true;
        }
        if (isInventoryKey(keyCode, scanCode) && closesOnInventoryKey() && !root.wantsTextInput()) {
            onEscape();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    protected List<CommandPalette.Command> commands() {
        return List.of();
    }

    public boolean openCommandPalette() {
        List<CommandPalette.Command> own = commands();
        if (own.isEmpty() && !CommandPalette.hasRegistered()) return false;
        CommandPalette.open(root, own);
        return true;
    }

    protected boolean isInventoryKey(int keyCode, int scanCode) {
        return minecraft != null && minecraft.options.keyInventory.matches(keyCode, scanCode);
    }

    protected boolean closesOnInventoryKey() {
        return false;
    }

    protected void onEscape() {
        onClose();
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (root.handleKeyReleased(keyCode, scanCode, modifiers)) return true;
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (root.handleCharTyped(codePoint, modifiers)) {
            closeIfEmpty();
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return pauses;
    }

    public void close() {
        root.forEachDescendant(w -> {
            if (w instanceof Committable field) {
                field.commitIfDirty();
            }
        });
        root.closeContextMenu();
        root.closeAllLayers();
        Minecraft mc = Minecraft.getInstance();
        Screen target = returnToParent ? effectiveParent() : null;
        mc.setScreen(target);
        resumeContent = false;
        if (target != null && cursorRecorded) {
            GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), savedCursorX, savedCursorY);
        }
        BBLibCursor.reset();
    }

    @Override
    public void onClose() {
        close();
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

    protected static void drawScrim(UiGraphics g, Rect rect) {
        Painter.scrim(g, rect);
    }
}
