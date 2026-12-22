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
import com.breakinblocks.bblib.ui.util.Modifiers;
import com.breakinblocks.bblib.ui.util.MouseButtons;
import com.breakinblocks.bblib.ui.widget.CommandPalette;
import com.breakinblocks.bblib.ui.widget.Window;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLMouse;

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
        this(title, Minecraft.getInstance().gui.screen(), Themes.getDefault());
    }

    protected BBScreen(Component title, @Nullable Screen parent) {
        this(title, parent, Themes.getDefault());
    }

    protected BBScreen(Component title, @Nullable Screen parent, Theme theme) {
        this(title, parent, theme, Minecraft.getInstance(), Minecraft.getInstance().font);
    }

    protected BBScreen(Component title, @Nullable Screen parent, Theme theme, Minecraft minecraft, Font font) {
        super(minecraft, font, title);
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
        return Minecraft.getInstance().gui.screen() == this;
    }

    public void openIfNotCurrent() {
        if (!isCurrent()) {
            Minecraft.getInstance().gui.setScreen(this);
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
            savedCursorX = mc.mouseHandler.getScaledXPos(mc.getWindow()) * mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth();
            savedCursorY = mc.mouseHandler.getScaledYPos(mc.getWindow()) * mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight();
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
    public void extractBackground(GuiGraphicsExtractor graphics) {
        if (dimBackground && (blurBackground || root.theme().blurBackground() || minecraft == null || minecraft.level == null)) {
            super.extractBackground(graphics);
            return;
        }
        if (dimBackground) {
            graphics.fill(0, 0, width, height, root.theme().color(ColorToken.OVERLAY_DIM));
        }
        if (minecraft != null) {
            minecraft.gui.hud.extractDeferredSubtitles();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        TextInputSync.update(this, root);
        root.renderFrame(graphics, mouseX, mouseY, partialTick);
        renderOverlay(graphics, mouseX, mouseY, partialTick);
    }

    protected void renderOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void tick() {
        super.tick();
        root.tick();
        closeIfEmpty();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (MouseButtons.fromInput(event.button()) == 3) {
            if (root.handleEscape()) {
                closeIfEmpty();
            } else {
                onEscape();
            }
            return true;
        }
        if (root.handleMouseClicked(event.x(), event.y(), MouseButtons.fromInput(event.button()))) {
            closeIfEmpty();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (root.handleMouseReleased(event.x(), event.y(), MouseButtons.fromInput(event.button()))) {
            closeIfEmpty();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (root.handleMouseDragged(event.x(), event.y(), MouseButtons.fromInput(event.button()), dragX, dragY)) return true;
        return super.mouseDragged(event, dragX, dragY);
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
    public boolean keyPressed(KeyEvent event) {
        if (root.handleKeyPressed(event.key(), event.keycode(), event.modifiers())) {
            closeIfEmpty();
            return true;
        }
        if (event.key() == InputConstants.KEY_K && Modifiers.ctrl(event.modifiers()) && openCommandPalette()) {
            return true;
        }
        if (event.key() == InputConstants.KEY_ESCAPE && shouldCloseOnEsc()) {
            onEscape();
            return true;
        }
        if (isInventoryKey(event) && closesOnInventoryKey() && !root.wantsTextInput()) {
            onEscape();
            return true;
        }
        return super.keyPressed(event);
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

    protected boolean isInventoryKey(KeyEvent event) {
        return minecraft != null && minecraft.options.keyInventory.matches(event);
    }

    protected boolean closesOnInventoryKey() {
        return false;
    }

    protected void onEscape() {
        onClose();
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (root.handleKeyReleased(event.key(), event.keycode(), event.modifiers())) return true;
        return super.keyReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (root.handleCharTyped(event.codepoint())) {
            closeIfEmpty();
            return true;
        }
        return super.charTyped(event);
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
        mc.gui.setScreen(target);
        resumeContent = false;
        if (target != null && cursorRecorded) {
            SDLMouse.SDL_WarpMouseInWindow(mc.getWindow().handle(), (float) savedCursorX, (float) savedCursorY);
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
