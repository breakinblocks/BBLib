package com.breakinblocks.bblib.ui.render;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.color.Colors;
import com.breakinblocks.bblib.ui.color.Theme;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.style.CornerMode;
import com.breakinblocks.bblib.ui.util.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3x2f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.mojang.datafixers.util.Either;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class UiGraphics {
    private final GuiGraphicsExtractor gui;
    private final Matrix3x2f pose;
    private final Font font;
    private Theme theme;
    private final int mouseX;
    private final int mouseY;
    private final float partialTick;

    private float offsetX;
    private float offsetY;
    private float scale = 1f;
    private float alpha = 1f;
    // Minecraft's GUI pose stack has only 16 entries. Reuse one snapshot per transform depth.
    private final List<SavedTransform> transformStack = new ArrayList<>();
    private int transformDepth;
    private final Deque<Float> alphaStack = new ArrayDeque<>();
    private final Deque<Theme> themeStack = new ArrayDeque<>();
    private int scissorDepth;
    @Nullable
    private Identifier cachedFontId;
    @Nullable
    private FontDescription cachedFont;

    @Nullable
    private TooltipRequest tooltip;

    public UiGraphics(GuiGraphicsExtractor gui, Theme theme, int mouseX, int mouseY, float partialTick) {
        this(gui, gui.pose(), Minecraft.getInstance().font, theme, mouseX, mouseY, partialTick);
    }

    UiGraphics(GuiGraphicsExtractor gui, Matrix3x2f pose, Font font, Theme theme, int mouseX, int mouseY, float partialTick) {
        this.gui = gui;
        this.pose = pose;
        this.font = font;
        this.theme = theme;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.partialTick = partialTick;
        this.alpha = theme.opacity();
    }

    public GuiGraphicsExtractor gui() {
        return gui;
    }

    public Font font() {
        return font;
    }

    public Theme theme() {
        return theme;
    }

    public void pushTheme(Theme newTheme) {
        themeStack.push(theme);
        theme = newTheme;
    }

    public void popTheme() {
        if (!themeStack.isEmpty()) {
            theme = themeStack.pop();
        }
    }

    public int color(ColorToken token) {
        return theme.color(token);
    }

    public float partialTick() {
        return partialTick;
    }

    public int mouseX() {
        return mouseX;
    }

    public int mouseY() {
        return mouseY;
    }

    public double localMouseX() {
        return (mouseX - offsetX) / scale;
    }

    public double localMouseY() {
        return (mouseY - offsetY) / scale;
    }

    public float alpha() {
        return alpha;
    }

    public float currentScale() {
        return scale;
    }

    public int toAbsX(double localX) {
        return Math.round(offsetX + (float) localX * scale);
    }

    public int toAbsY(double localY) {
        return Math.round(offsetY + (float) localY * scale);
    }

    private static final class SavedTransform {
        final Matrix3x2f pose = new Matrix3x2f();
        float offsetX;
        float offsetY;
        float scale;
    }

    public void pushTranslate(int dx, int dy) {
        pushTransform(dx, dy, 1f);
    }

    public void pushTransform(int dx, int dy, float s) {
        if (transformDepth == transformStack.size()) {
            transformStack.add(new SavedTransform());
        }
        SavedTransform saved = transformStack.get(transformDepth++);
        saved.pose.set(pose);
        saved.offsetX = offsetX;
        saved.offsetY = offsetY;
        saved.scale = scale;

        pose.translate(dx, dy);
        if (s != 1f) {
            pose.scale(s, s);
        }
        offsetX += dx * scale;
        offsetY += dy * scale;
        scale *= s;
    }

    public void popTransform() {
        if (transformDepth == 0) {
            throw new IllegalStateException("No UI transform to pop");
        }
        SavedTransform saved = transformStack.get(--transformDepth);
        pose.set(saved.pose);
        offsetX = saved.offsetX;
        offsetY = saved.offsetY;
        scale = saved.scale;
    }

    public void nextStratum() {
        gui.nextStratum();
    }

    public void pushAlpha(float multiplier) {
        alphaStack.push(alpha);
        alpha = Math.max(0f, Math.min(1f, alpha * multiplier));
    }

    public void popAlpha() {
        if (!alphaStack.isEmpty()) {
            alpha = alphaStack.pop();
        }
    }

    public int apply(int color) {
        return Colors.multiplyAlpha(color, alpha);
    }

    public void pushScissor(Rect local) {
        gui.enableScissor(Math.min(local.x(), local.right()), Math.min(local.y(), local.bottom()),
                Math.max(local.x(), local.right()), Math.max(local.y(), local.bottom()));
        scissorDepth++;
    }

    public void popScissor() {
        if (scissorDepth > 0) {
            gui.disableScissor();
            scissorDepth--;
        }
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        if (Colors.alpha(color) == 0 || alpha <= 0f) return;
        gui.fill(x1, y1, x2, y2, apply(color));
    }

    public void fill(Rect r, int color) {
        fill(r.x(), r.y(), r.right(), r.bottom(), color);
    }

    public void fillGradient(int x1, int y1, int x2, int y2, int from, int to) {
        if (alpha <= 0f) return;
        gui.fillGradient(x1, y1, x2, y2, apply(from), apply(to));
    }

    public void fillGradient(Rect r, int from, int to) {
        fillGradient(r.x(), r.y(), r.right(), r.bottom(), from, to);
    }

    public void hLine(int x1, int x2, int y, int color) {
        fill(Math.min(x1, x2), y, Math.max(x1, x2) + 1, y + 1, color);
    }

    public void vLine(int x, int y1, int y2, int color) {
        fill(x, Math.min(y1, y2), x + 1, Math.max(y1, y2) + 1, color);
    }

    public void outline(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) return;
        fill(x, y, x + w, y + 1, color);
        fill(x, y + h - 1, x + w, y + h, color);
        fill(x, y + 1, x + 1, y + h - 1, color);
        fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public void outline(Rect r, int color) {
        outline(r.x(), r.y(), r.w(), r.h(), color);
    }

    public void bevel(Rect r, int light, int dark) {
        fill(r.x(), r.y(), r.right() - 1, r.y() + 1, light);
        fill(r.x(), r.y(), r.x() + 1, r.bottom() - 1, light);
        fill(r.x() + 1, r.bottom() - 1, r.right(), r.bottom(), dark);
        fill(r.right() - 1, r.y() + 1, r.right(), r.bottom(), dark);
    }

    public void box(Rect r, int background, int border) {
        fill(r, background);
        outline(r, border);
    }

    public float physicalScale() {
        return (float) Minecraft.getInstance().getWindow().getGuiScale() * scale;
    }

    public void roundFill(Rect r, int radius, CornerMode mode, int color) {
        Shapes.fill(this, r, Corners.all(radius), mode, Paint.solid(color));
    }

    public void roundFill(Rect r, Corners corners, CornerMode mode, Paint paint) {
        Shapes.fill(this, r, corners, mode, paint);
    }

    public void roundOutline(Rect r, int radius, CornerMode mode, int width, int color) {
        Shapes.ring(this, r, Corners.all(radius), mode, width, Paint.solid(color));
    }

    public void roundOutline(Rect r, Corners corners, CornerMode mode, int width, Paint paint) {
        Shapes.ring(this, r, corners, mode, width, paint);
    }

    public void blitTinted(Identifier texture, int x, int y, int w, int h, float u, float v, int srcW, int srcH, int texW, int texH, int color) {
        if (alpha <= 0f || w <= 0 || h <= 0) return;
        gui.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, w, h, srcW, srcH, texW, texH, apply(color));
    }

    public void blurBehind() {
        gui.blurBeforeThisStratum();
    }

    private int tint() {
        return apply(0xFFFFFFFF);
    }

    public void blit(Identifier texture, int x, int y, int u, int v, int w, int h) {
        blit(texture, x, y, u, v, w, h, 256, 256);
    }

    public void blit(Identifier texture, int x, int y, float u, float v, int w, int h, int texW, int texH) {
        if (alpha <= 0f) return;
        gui.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, w, h, texW, texH, tint());
    }

    public void blitScaled(Identifier texture, int x, int y, int w, int h, float u, float v, int uW, int vH, int texW, int texH) {
        if (alpha <= 0f) return;
        gui.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, w, h, uW, vH, texW, texH, tint());
    }

    public void sprite(Identifier sprite, int x, int y, int w, int h) {
        if (alpha <= 0f) return;
        gui.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, tint());
    }

    public void sprite(Identifier sprite, Rect r) {
        sprite(sprite, r.x(), r.y(), r.w(), r.h());
    }

    public void sprite(Identifier sprite, int x, int y, int w, int h, int tint) {
        if (alpha <= 0f) return;
        gui.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, apply(tint));
    }

    public void spriteRegion(Identifier sprite, int spriteW, int spriteH, int uOff, int vOff, int x, int y, int w, int h) {
        if (alpha <= 0f) return;
        gui.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, spriteW, spriteH, uOff, vOff, x, y, w, h, tint());
    }

    public void atlasSprite(TextureAtlasSprite sprite, int x, int y, int w, int h, int tint) {
        if (alpha <= 0f) return;
        gui.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, apply(tint));
    }

    public void tiledAtlasSprite(TextureAtlasSprite sprite, int x, int y, int w, int h, int tint) {
        int rowsLeft = h;
        int yCursor = y + h;
        while (rowsLeft > 0) {
            int rowH = Math.min(16, rowsLeft);
            yCursor -= rowH;
            int colsLeft = w;
            int xCursor = x;
            while (colsLeft > 0) {
                int colW = Math.min(16, colsLeft);
                atlasSprite(sprite, xCursor, yCursor, colW, rowH, tint);
                xCursor += colW;
                colsLeft -= colW;
            }
            rowsLeft -= rowH;
        }
    }

    @Nullable
    public ScreenRectangle scissorArea() {
        return com.breakinblocks.bblib.platform.ClientServices.PLATFORM.peekScissor(gui);
    }

    public void submitPictureInPicture(PictureInPictureRenderState state) {
        com.breakinblocks.bblib.platform.ClientServices.PLATFORM.submitPictureInPicture(gui, state);
    }

    public static EntityRenderState entityRenderState(LivingEntity entity) {
        EntityRenderer<? super LivingEntity, ?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, 1f);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        return state;
    }

    public void entity(EntityRenderState state, Rect local, float size, Vector3f translation,
                       Quaternionf rotation, @Nullable Quaternionf cameraAngle) {
        if (alpha <= 0f) return;
        gui.entity(state, size * scale, translation, rotation, cameraAngle,
                toAbsX(local.x()), toAbsY(local.y()), toAbsX(local.right()), toAbsY(local.bottom()));
    }

    public void item(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        gui.item(stack, x, y);
    }

    public void itemWithDecorations(ItemStack stack, int x, int y) {
        itemWithDecorations(stack, x, y, null);
    }

    public void itemWithDecorations(ItemStack stack, int x, int y, @Nullable String countText) {
        if (stack.isEmpty()) return;
        gui.item(stack, x, y);
        gui.itemDecorations(font, stack, x, y, countText);
    }

    @Nullable
    private FontDescription fontOverride() {
        Identifier id = theme.font();
        if (id == null) return null;
        if (!id.equals(cachedFontId)) {
            cachedFontId = id;
            cachedFont = new FontDescription.Resource(id);
        }
        return cachedFont;
    }

    private Component withFont(Component text) {
        FontDescription override = fontOverride();
        if (override == null) return text;
        return Component.empty().withStyle(Style.EMPTY.withFont(override)).append(text);
    }

    private FormattedCharSequence withFont(FormattedCharSequence text) {
        FontDescription override = fontOverride();
        if (override == null) return text;
        return sink -> text.accept((index, style, codepoint) ->
                sink.accept(index, style.getFont().equals(FontDescription.DEFAULT) ? style.withFont(override) : style, codepoint));
    }

    public int textWidth(Component text) {
        return font.width(withFont(text));
    }

    public int textWidth(String text) {
        if (fontOverride() == null) return font.width(text);
        return font.width(withFont(Component.literal(text)));
    }

    public int lineHeight() {
        return font.lineHeight;
    }

    private boolean textVisible() {
        return alpha > 0.02f;
    }

    public void text(Component text, int x, int y, int color) {
        text(text, x, y, color, theme.textShadow());
    }

    public void text(Component text, int x, int y, int color, boolean shadow) {
        if (!textVisible()) return;
        gui.text(font, withFont(text), x, y, apply(color), shadow);
    }

    public void text(String text, int x, int y, int color, boolean shadow) {
        if (!textVisible()) return;
        if (fontOverride() != null) {
            gui.text(font, withFont(Component.literal(text)), x, y, apply(color), shadow);
            return;
        }
        gui.text(font, text, x, y, apply(color), shadow);
    }

    public void text(FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        if (!textVisible()) return;
        gui.text(font, withFont(text), x, y, apply(color), shadow);
    }

    public void centeredText(Component text, int centerX, int y, int color) {
        centeredText(text, centerX, y, color, theme.textShadow());
    }

    public void centeredText(Component text, int centerX, int y, int color, boolean shadow) {
        text(text, centerX - textWidth(text) / 2, y, color, shadow);
    }

    public void centeredText(String text, int centerX, int y, int color, boolean shadow) {
        text(text, centerX - textWidth(text) / 2, y, color, shadow);
    }

    public void rightText(Component text, int rightX, int y, int color) {
        rightText(text, rightX, y, color, theme.textShadow());
    }

    public void rightText(Component text, int rightX, int y, int color, boolean shadow) {
        text(text, rightX - textWidth(text), y, color, shadow);
    }

    public void textIn(Component text, Rect r, int color, Align horizontal, Align vertical) {
        textIn(text, r, color, horizontal, vertical, theme.textShadow());
    }

    public void textIn(Component text, Rect r, int color, Align horizontal, Align vertical, boolean shadow) {
        int w = textWidth(text);
        int x = r.x() + horizontal.offset(r.w(), w);
        int y = r.y() + (vertical == Align.CENTER ? TextUtil.centerY(r.h()) : vertical.offset(r.h(), font.lineHeight - 1));
        text(text, x, y, color, shadow);
    }

    public List<FormattedCharSequence> wrap(FormattedText text, int width) {
        if (fontOverride() != null && text instanceof Component component) {
            return font.split(withFont(component), Math.max(1, width));
        }
        return font.split(text, Math.max(1, width));
    }

    public int wrappedText(Component text, int x, int y, int width, int color) {
        return wrappedText(text, x, y, width, color, theme.textShadow());
    }

    public int wrappedText(Component text, int x, int y, int width, int color, boolean shadow) {
        List<FormattedCharSequence> lines = wrap(text, width);
        int cursor = y;
        for (FormattedCharSequence line : lines) {
            text(line, x, cursor, color, shadow);
            cursor += font.lineHeight;
        }
        return cursor - y;
    }

    public String fit(Component text, int maxWidth) {
        return fit(text.getString(), maxWidth);
    }

    public String fit(String text, int maxWidth) {
        if (textWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellipsisWidth = textWidth(ellipsis);
        return substrByWidth(text, Math.max(0, maxWidth - ellipsisWidth)) + ellipsis;
    }

    public Component shorten(Component text, int maxWidth) {
        if (textWidth(text) <= maxWidth) return text;
        Component ellipsis = Component.literal("...").withStyle(text.getStyle());
        int ellipsisWidth = textWidth(ellipsis);
        if (ellipsisWidth > maxWidth) return Component.empty();
        MutableComponent shortened = Component.empty();
        int[] room = {maxWidth - ellipsisWidth};
        text.visit((style, part) -> {
            int end = 0;
            while (end < part.length()) {
                int next = part.offsetByCodePoints(end, 1);
                int glyph = textWidth(Component.literal(part.substring(end, next)).withStyle(style));
                if (glyph > room[0]) break;
                room[0] -= glyph;
                end = next;
            }
            if (end > 0) shortened.append(Component.literal(part.substring(0, end)).withStyle(style));
            return end < part.length() ? Optional.of(true) : Optional.empty();
        }, Style.EMPTY);
        return shortened.append(ellipsis);
    }

    public String headerText(Component text, int maxWidth) {
        String raw = text.getString();
        if (theme.uppercaseHeaders()) {
            raw = raw.toUpperCase(Locale.ROOT);
        }
        return textWidth(raw) <= maxWidth ? raw : substrByWidth(raw, Math.max(0, maxWidth));
    }

    private String substrByWidth(String text, int maxWidth) {
        if (fontOverride() == null) return font.plainSubstrByWidth(text, maxWidth);
        int end = text.length();
        while (end > 0 && textWidth(text.substring(0, end)) > maxWidth) end--;
        return text.substring(0, end);
    }

    public void tooltip(Component line) {
        tooltip(List.of(line));
    }

    public void tooltip(List<Component> lines) {
        if (lines.isEmpty()) return;
        tooltip = new TooltipRequest(new ArrayList<>(lines), Optional.empty(), null, null, mouseX, mouseY);
    }

    public void tooltip(List<Component> lines, Optional<TooltipComponent> extra) {
        if (lines.isEmpty() && extra.isEmpty()) return;
        tooltip = new TooltipRequest(new ArrayList<>(lines), extra, null, null, mouseX, mouseY);
    }

    public void tooltipAt(List<Component> lines, int absX, int absY) {
        if (lines.isEmpty()) return;
        tooltip = new TooltipRequest(new ArrayList<>(lines), Optional.empty(), null, null, absX, absY);
    }

    public void itemTooltip(ItemStack stack) {
        if (stack.isEmpty()) return;
        tooltip = new TooltipRequest(null, Optional.empty(), stack, null, mouseX, mouseY);
    }

    public void rawTooltip(List<Either<FormattedText, TooltipComponent>> elements) {
        if (elements.isEmpty()) return;
        tooltip = new TooltipRequest(null, Optional.empty(), null, new ArrayList<>(elements), mouseX, mouseY);
    }

    public boolean hasTooltip() {
        return tooltip != null;
    }

    public void clearTooltip() {
        tooltip = null;
    }

    public void flushTooltip() {
        TooltipRequest request = tooltip;
        tooltip = null;
        if (request == null) return;
        if (request.stack != null) {
            gui.setTooltipForNextFrame(font, request.stack, request.x, request.y);
        } else if (request.raw != null) {
            com.breakinblocks.bblib.platform.ClientServices.PLATFORM.renderTooltip(gui, font, request.raw, request.x, request.y);
        } else if (request.lines != null) {
            gui.setTooltipForNextFrame(font, request.lines, request.extra, request.x, request.y);
        }
    }

    private record TooltipRequest(@Nullable List<Component> lines, Optional<TooltipComponent> extra, @Nullable ItemStack stack,
                                  @Nullable List<Either<FormattedText, TooltipComponent>> raw, int x, int y) {
    }
}
