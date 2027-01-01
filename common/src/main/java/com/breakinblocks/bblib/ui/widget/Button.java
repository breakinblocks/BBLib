package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.anim.AnimatedFloat;
import com.breakinblocks.bblib.ui.anim.Motion;
import com.breakinblocks.bblib.ui.style.ControlSize;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceStyle;
import com.breakinblocks.bblib.ui.core.CursorType;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.util.UiSounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import com.breakinblocks.bblib.fluid.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class Button extends Widget {
    public enum Variant {
        DEFAULT,
        PRIMARY,
        SECONDARY,
        OUTLINE,
        GHOST,
        DESTRUCTIVE,
        LINK;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Variant parse(String text) {
            for (Variant variant : values()) {
                if (variant.id().equalsIgnoreCase(text == null ? "" : text.strip())) return variant;
            }
            return DEFAULT;
        }
    }

    @Nullable
    private Supplier<Component> label;
    private Variant variant = Variant.DEFAULT;
    @Nullable
    private String surfaceKind;
    @Nullable
    private ControlSize controlSize;
    private final AnimatedFloat hoverAnim = new AnimatedFloat(0f);
    @Nullable
    private Supplier<ResourceLocation> icon;
    private int iconSize = 16;
    @Nullable
    private Consumer<Button> onPress;
    @Nullable
    private Consumer<Button> onRightPress;
    @Nullable
    private BooleanSupplier selected;
    private boolean pressed;
    private boolean playSound = true;
    private boolean drawBackground = true;
    private int padding = 4;
    private Align textAlign = Align.CENTER;
    private boolean fitText = true;

    public Button() {
        focusable(true);
    }

    public Button(Component label) {
        this();
        this.label = () -> label;
    }

    public Button(Component label, Runnable onPress) {
        this(label);
        this.onPress = b -> onPress.run();
    }

    public Button(Component label, Consumer<Button> onPress) {
        this(label);
        this.onPress = onPress;
    }

    public static Button of(String literal, Runnable onPress) {
        return new Button(Component.literal(literal), onPress);
    }

    public Button label(Component label) {
        this.label = () -> label;
        return this;
    }

    public Button label(Supplier<Component> label) {
        this.label = label;
        return this;
    }

    @Nullable
    public Component currentLabel() {
        return label == null ? null : label.get();
    }

    public Button icon(ResourceLocation sprite) {
        this.icon = () -> sprite;
        return this;
    }

    public Button icon(Supplier<ResourceLocation> sprite) {
        this.icon = sprite;
        return this;
    }

    public Button iconSize(int size) {
        this.iconSize = size;
        return this;
    }

    @Nullable
    private Supplier<ItemStack> itemIcon;
    @Nullable
    private Supplier<FluidStack> fluidIcon;

    public Button itemIcon(Supplier<ItemStack> stack) {
        this.itemIcon = stack;
        this.fluidIcon = null;
        this.icon = null;
        return this;
    }

    public Button itemIcon(ItemStack stack) {
        return itemIcon(() -> stack);
    }

    public Button fluidIcon(Supplier<FluidStack> stack) {
        this.fluidIcon = stack;
        this.itemIcon = null;
        this.icon = null;
        return this;
    }

    private boolean hasAnyIcon() {
        return icon != null || itemIcon != null || fluidIcon != null;
    }

    private void drawIcon(UiGraphics g, int x, int y) {
        if (icon != null) {
            ResourceLocation sprite = icon.get();
            if (sprite != null) g.sprite(sprite, x, y, iconSize, iconSize);
        } else if (itemIcon != null) {
            ItemStack stack = itemIcon.get();
            if (stack == null || stack.isEmpty()) return;
            if (iconSize == 16) {
                g.item(stack, x, y);
            } else {
                g.pushTransform(x, y, iconSize / 16f);
                g.item(stack, 0, 0);
                g.popTransform();
            }
        } else if (fluidIcon != null) {
            FluidStack stack = fluidIcon.get();
            if (stack == null || stack.isEmpty()) return;
            PagedGrid.drawFluidCell(g, stack, new Rect(x - 1, y - 1, iconSize + 2, iconSize + 2));
        }
    }

    @Override
    @Nullable
    public CursorType cursor() {
        return isEnabled() ? CursorType.HAND : null;
    }

    public Button onPress(Runnable action) {
        this.onPress = b -> action.run();
        return this;
    }

    public Button onPress(Consumer<Button> action) {
        this.onPress = action;
        return this;
    }

    public Button onRightPress(Runnable action) {
        this.onRightPress = b -> action.run();
        return this;
    }

    public Button selectedWhen(BooleanSupplier condition) {
        this.selected = condition;
        return this;
    }

    public boolean isSelected() {
        return selected != null && selected.getAsBoolean();
    }

    public Button sound(boolean play) {
        this.playSound = play;
        return this;
    }

    public Button flat(boolean flat) {
        this.drawBackground = !flat;
        return this;
    }

    public Button padding(int padding) {
        this.padding = padding;
        return this;
    }

    public Button variant(Variant variant) {
        this.variant = variant == null ? Variant.DEFAULT : variant;
        return this;
    }

    public Variant variant() {
        return variant;
    }

    public Button primary() {
        return variant(Variant.PRIMARY);
    }

    public Button secondary() {
        return variant(Variant.SECONDARY);
    }

    public Button outline() {
        return variant(Variant.OUTLINE);
    }

    public Button ghost() {
        return variant(Variant.GHOST);
    }

    public Button destructive() {
        return variant(Variant.DESTRUCTIVE);
    }

    public Button link() {
        return variant(Variant.LINK);
    }

    public Button surface(@Nullable String kind) {
        this.surfaceKind = kind;
        return this;
    }

    public String surfaceKind() {
        if (surfaceKind != null) return surfaceKind;
        return variant == Variant.DEFAULT ? SurfaceKind.BUTTON : SurfaceKind.variant(SurfaceKind.BUTTON, variant.id());
    }

    public Button controlSize(@Nullable ControlSize size) {
        this.controlSize = size;
        if (size != null) {
            this.padding = size.padding();
        }
        invalidateLayout();
        return this;
    }

    @Nullable
    public ControlSize controlSize() {
        return controlSize;
    }

    public Button textAlign(Align align) {
        this.textAlign = align;
        return this;
    }

    public Button fitText(boolean fit) {
        this.fitText = fit;
        return this;
    }

    public boolean isPressed() {
        return pressed;
    }

    @Override
    protected Size measure() {
        int w = width();
        int h = height();
        if (w <= 0) {
            int textW = label != null ? TextUtil.font().width(label.get()) : 0;
            int iconW = hasAnyIcon() ? iconSize + (textW > 0 ? 2 : 0) : 0;
            w = textW + iconW + padding * 2;
            if (hasAnyIcon() && textW == 0) {
                w = iconSize + 4;
            }
        }
        if (h <= 0) {
            h = Math.max(hasAnyIcon() ? iconSize + 4 : 0, controlSize != null ? controlSize.height() : 14);
        }
        if (controlSize == ControlSize.ICON && width() <= 0) {
            w = h;
        }
        return new Size(w, h);
    }

    public Painter.ButtonState state() {
        return new Painter.ButtonState(isEnabled(), isHovered(), pressed, isSelected(), isFocused());
    }

    public float hoverAmount() {
        return hoverAnim.get();
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect r = localRect();
        Painter.ButtonState state = state();
        float hover = Motion.follow(hoverAnim, state.hovered() && state.enabled() ? 1f : 0f, g.theme());
        String kind = surfaceKind();
        if (drawBackground) {
            SurfaceStyle.Resolved style = Painter.button(g, r, state, kind, hover);
            r = r.offset(style.offsetX(), style.offsetY());
        } else if (state.hovered() && state.enabled()) {
            Painter.hoverTint(g, r);
        }
        paintContent(g, r, state);
        if (variant == Variant.LINK && state.hovered() && state.enabled() && label != null) {
            int textW = Math.min(g.textWidth(label.get()), r.w() - padding * 2);
            int x = r.x() + padding + textAlign.offset(r.w() - padding * 2, textW);
            int y = r.y() + Math.min(TextUtil.centerY(r.h()) + 9, r.h() - 1);
            g.fill(x, y, x + textW, y + 1, Painter.buttonTextColor(g, state, kind));
        }
    }

    protected void paintContent(UiGraphics g, Rect r, Painter.ButtonState state) {
        String kind = surfaceKind();
        int color = Painter.buttonTextColor(g, state, kind);
        Component text = label != null ? label.get() : null;
        boolean hasIcon = hasAnyIcon();
        int textW = text != null ? g.textWidth(text) : 0;
        int contentW = textW + (hasIcon ? iconSize + (textW > 0 ? 2 : 0) : 0);
        int available = r.w() - padding * 2;
        String fitted = null;
        if (text != null && fitText && contentW > available) {
            int textAvail = Math.max(0, available - (hasIcon ? iconSize + 2 : 0));
            fitted = g.fit(text, textAvail);
            textW = g.textWidth(fitted);
            contentW = textW + (hasIcon ? iconSize + 2 : 0);
        }
        int x = r.x() + padding + textAlign.offset(available, contentW);
        if (hasIcon) {
            int iy = r.y() + (r.h() - iconSize) / 2;
            if (textW == 0) {
                x = r.x() + (r.w() - iconSize) / 2;
            }
            drawIcon(g, x, iy);
            x += iconSize + (textW > 0 ? 2 : 0);
        }
        if (text != null) {
            int ty = r.y() + TextUtil.centerY(r.h());
            boolean shadow = Painter.buttonTextShadow(g, state, kind);
            if (fitted != null) {
                g.text(fitted, x, ty, color, shadow);
            } else {
                g.text(text, x, ty, color, shadow);
            }
        }
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (button == 0) {
            pressed = true;
            requestFocus();
            return true;
        }
        if (button == 1 && onRightPress != null) {
            press(onRightPress);
            return true;
        }
        return false;
    }

    @Override
    protected boolean onMouseReleased(double lx, double ly, int button) {
        if (button == 0 && pressed) {
            pressed = false;
            if (contains(lx, ly) && isEnabled()) {
                press(onPress);
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean onKeyPressed(int key, int scanCode, int modifiers) {
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_NUMPADENTER) {
            press(onPress);
            return true;
        }
        return false;
    }

    protected void press(@Nullable Consumer<Button> action) {
        if (playSound) {
            UiSounds.click();
        }
        if (action != null) {
            action.accept(this);
        }
    }

    public void click() {
        press(onPress);
    }
}
