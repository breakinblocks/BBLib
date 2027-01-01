package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.style.TextSize;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.TextLinks;
import com.breakinblocks.bblib.ui.util.TextUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class Label extends Widget {
    private Supplier<Component> text;
    @Nullable
    private IntSupplier color;
    private ColorToken colorToken = ColorToken.TEXT;
    private Align horizontal = Align.START;
    private Align vertical = Align.START;
    @Nullable
    private Boolean shadow;
    private boolean fitToWidth;
    private boolean shrinkToFit;
    private float scale = 1f;
    private boolean header;
    private double mouseX = -1;
    private double mouseY = -1;
    private int textX;
    private int textY;
    private float textScale = 1f;
    private boolean styled;
    @Nullable
    private Component hiddenText;
    @Nullable
    private Component shown;

    public Label(Component text) {
        this.text = () -> text;
    }

    public Label(Supplier<Component> text) {
        this.text = text;
    }

    public static Label of(String literal) {
        return new Label(Component.literal(literal));
    }

    public Label text(Component text) {
        this.text = () -> text;
        return this;
    }

    public Label text(Supplier<Component> text) {
        this.text = text;
        return this;
    }

    public Component currentText() {
        return text.get();
    }

    public Label color(int argb) {
        this.color = () -> argb;
        return this;
    }

    public Label color(IntSupplier argb) {
        this.color = argb;
        return this;
    }

    public Label colorToken(ColorToken token) {
        this.colorToken = token;
        this.color = null;
        return this;
    }

    public Label dim() {
        return colorToken(ColorToken.TEXT_DIM);
    }

    public Label title() {
        return colorToken(ColorToken.TEXT_TITLE);
    }

    public Label align(Align horizontal) {
        this.horizontal = horizontal;
        return this;
    }

    public Label align(Align horizontal, Align vertical) {
        this.horizontal = horizontal;
        this.vertical = vertical;
        return this;
    }

    public Label centered() {
        return align(Align.CENTER, Align.CENTER);
    }

    public Label shadow(boolean shadow) {
        this.shadow = shadow;
        return this;
    }

    public Label fitToWidth(boolean fit) {
        this.fitToWidth = fit;
        return this;
    }

    public Label shrinkToFit(boolean shrink) {
        this.shrinkToFit = shrink;
        return this;
    }

    public Label scale(float scale) {
        this.scale = Math.max(0.1f, scale);
        return this;
    }

    public Label textSize(TextSize size) {
        return scale(size.scale());
    }

    public float textScale() {
        return scale;
    }

    public Label header(boolean header) {
        this.header = header;
        return this;
    }

    @Override
    protected Size measure() {
        Component component = text.get();
        var font = TextUtil.font();
        int w = Math.round(font.width(component) * scale);
        int h = Math.round(font.lineHeight * scale);
        if (width() > 0 && height() > 0) {
            return new Size(width(), height());
        }
        return new Size(w, Math.max(h, height()));
    }

    @Nullable
    private Style styleAt(double lx, double ly) {
        if (!styled) return null;
        double ty = (ly - textY) / textScale;
        if (ty < 0 || ty >= TextUtil.font().lineHeight) return null;
        return shown == null ? null : TextLinks.styleAt(shown, (lx - textX) / textScale);
    }

    @Override
    protected void onMouseMoved(double lx, double ly) {
        mouseX = lx;
        mouseY = ly;
    }

    @Override
    @Nullable
    public CursorType cursor() {
        return isHovered() && TextLinks.isLink(styleAt(mouseX, mouseY)) ? CursorType.HAND : null;
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        return button == 0 && TextLinks.click(styleAt(lx, ly));
    }

    protected int resolveColor(UiGraphics g) {
        if (!isEnabled()) return g.color(ColorToken.TEXT_DISABLED);
        return color != null ? color.getAsInt() : g.color(colorToken);
    }

    @Override
    @Nullable
    protected List<Component> resolveTooltip() {
        List<Component> lines = super.resolveTooltip();
        return hiddenText != null && (lines == null || lines.isEmpty()) ? List.of(hiddenText) : lines;
    }

    @Override
    protected void paint(UiGraphics g) {
        Component component = text.get();
        hiddenText = null;
        shown = null;
        if (component == null) return;
        boolean useShadow = shadow != null ? shadow : g.theme().textShadow();
        int color = resolveColor(g);
        String rendered = header ? g.headerText(component, Integer.MAX_VALUE) : null;
        var font = g.font();
        int available = width() > 0 ? width() : Integer.MAX_VALUE;
        float effectiveScale = scale;
        if (shrinkToFit && available != Integer.MAX_VALUE) {
            int fullWidth = rendered != null ? g.textWidth(rendered) : g.textWidth(component);
            if (fullWidth * scale > available) {
                float crisp = TextUtil.crispScale((float) available / fullWidth, g.physicalScale());
                if (crisp >= TextUtil.MIN_READABLE_SCALE) {
                    effectiveScale = crisp;
                } else {
                    if (scale > 1f) {
                        float normal = TextUtil.crispScale(1f, g.physicalScale());
                        effectiveScale = normal >= TextUtil.MIN_READABLE_SCALE ? normal : 1f;
                    }
                    int room = (int) (available / effectiveScale);
                    hiddenText = component;
                    if (rendered != null) rendered = g.shorten(Component.literal(rendered), room).getString();
                    else component = g.shorten(component, room);
                }
            }
        }
        if (fitToWidth && hiddenText == null && available != Integer.MAX_VALUE) {
            rendered = g.fit(rendered != null ? rendered : component.getString(), Math.round(available / effectiveScale));
        }
        int textWidth = rendered != null ? g.textWidth(rendered) : g.textWidth(component);
        int textHeight = vertical == Align.CENTER ? TextUtil.CAP_HEIGHT : font.lineHeight - 1;
        int drawW = Math.round(textWidth * effectiveScale);
        int drawH = Math.round(textHeight * effectiveScale);
        int x = horizontal.offset(width() > 0 ? width() : drawW, drawW);
        int areaH = height() > 0 ? height() : drawH;
        int y = vertical == Align.CENTER ? Math.floorDiv(areaH - drawH, 2) : vertical.offset(areaH, drawH);
        textX = x;
        textY = y;
        textScale = effectiveScale;
        styled = rendered == null;
        shown = component;
        if (isHovered()) {
            Component tip = TextLinks.tooltip(styleAt(mouseX, mouseY));
            if (tip != null) g.tooltip(tip);
        }
        if (effectiveScale != 1f) {
            g.pushTransform(x, y, effectiveScale);
            if (rendered != null) {
                g.text(rendered, 0, 0, color, useShadow);
            } else {
                g.text(component, 0, 0, color, useShadow);
            }
            g.popTransform();
        } else if (rendered != null) {
            g.text(rendered, x, y, color, useShadow);
        } else {
            g.text(component, x, y, color, useShadow);
        }
    }
}
